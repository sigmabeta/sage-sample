package net.sigmabeta.sage.sample.identity

import net.sigmabeta.sage.sample.database.SampleDatabase
import net.sigmabeta.sage.sample.database.UserEntity
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

/**
 * [UserDirectory] over the `users` table.
 *
 * Each User gets a random [SALT_BYTES]-byte salt and a PBKDF2-HMAC-SHA256 verifier derived with
 * [iterations] rounds, or [demoIterations] for a Demo account; the row records the algorithm and
 * count, so verification uses whatever produced the stored hash and the default can be raised without
 * touching old rows. Hashes compare in constant time. An unknown username still runs one derivation
 * against a throwaway salt, so the response time does not reveal which usernames exist.
 */
class RoomUserDirectory internal constructor(
    database: SampleDatabase,
    private val iterations: Int,
    private val derive: PasswordKdf,
    private val demoIterations: Int = DEMO_ACCOUNT_PBKDF2_ITERATIONS,
) : UserDirectory {
    constructor(
        database: SampleDatabase,
        iterations: Int = DEFAULT_PBKDF2_ITERATIONS,
    ) : this(database, iterations, ::pbkdf2HmacSha256)

    private val users = database.userDao()
    private val random = SecureRandom()

    override suspend fun verify(username: String, password: String): User? {
        val row = users.findByUsername(username)
        if (row == null || row.kdfAlgorithm != PBKDF2_ALGORITHM) {
            // Discarded deliberately: the derivation equalises timing, so an unknown username
            // takes as long to reject as a wrong password.
            val _ = derive(password.toCharArray(), random.nextBytes(SALT_BYTES), iterations)
            return null
        }
        val candidate = derive(password.toCharArray(), row.salt.fromBase64(), row.kdfIterations)
        return if (MessageDigest.isEqual(candidate, row.passwordHash.fromBase64())) row.toUser() else null
    }

    /**
     * Checks the username first, so a taken name is `null` without a derivation. Two concurrent
     * registrations of one new name both pass that check; the loser's insert aborts on the unique
     * index and throws.
     */
    override suspend fun register(username: String, password: String): User? =
        insert(username, password, iterations)

    /** As [register], with the verifier derived at [demoIterations]. */
    override suspend fun registerDemoAccount(account: DemoAccount): User? =
        insert(account.username, account.password, demoIterations)

    private suspend fun insert(username: String, password: String, rounds: Int): User? {
        if (users.findByUsername(username) != null) return null
        val salt = random.nextBytes(SALT_BYTES)
        val row = UserEntity(
            id = UUID.randomUUID().toString(),
            username = username,
            passwordHash = derive(password.toCharArray(), salt, rounds).toBase64(),
            salt = salt.toBase64(),
            kdfAlgorithm = PBKDF2_ALGORITHM,
            kdfIterations = rounds,
        )
        users.insert(row)
        return row.toUser()
    }
}

internal fun UserEntity.toUser(): User = User(id = id, username = username)
