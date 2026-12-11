package net.sigmabeta.sage.sample.identity

import kotlinx.coroutines.test.runTest
import net.sigmabeta.sage.sample.database.SampleDatabases
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RoomUserDirectoryTest {
    private val database = SampleDatabases.inMemory()
    private var kdfRuns = 0
    private val directory = RoomUserDirectory(
        database = database,
        iterations = TEST_ITERATIONS,
        derive = { password, salt, iterations ->
            kdfRuns++
            pbkdf2HmacSha256(password, salt, iterations)
        },
    )

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun `a registered user signs in with their password`() = runTest {
        val registered = directory.register("alice", "correct horse")

        assertNotNull(registered)
        assertEquals("alice", registered!!.username)
        assertEquals(registered, directory.verify("alice", "correct horse"))
    }

    @Test
    fun `a wrong password is rejected`() = runTest {
        directory.register("alice", "correct horse")

        assertNull(directory.verify("alice", "battery staple"))
        assertNull(directory.verify("alice", ""))
    }

    @Test
    fun `an unknown username is rejected`() = runTest {
        directory.register("alice", "correct horse")

        assertNull(directory.verify("bob", "correct horse"))
    }

    @Test
    fun `the username is case sensitive`() = runTest {
        directory.register("alice", "correct horse")

        assertNull(directory.verify("Alice", "correct horse"))
        assertNull(directory.verify("ALICE", "correct horse"))
    }

    @Test
    fun `nothing is trimmed from the username or the password`() = runTest {
        directory.register("alice", "correct horse")

        assertNull(directory.verify(" alice", "correct horse"))
        assertNull(directory.verify("alice ", "correct horse"))
        assertNull(directory.verify("alice", "correct horse "))
        assertNull(directory.verify("alice", " correct horse"))
    }

    @Test
    fun `a taken username is not registered again and keeps its password`() = runTest {
        val first = directory.register("alice", "correct horse")

        assertNull(directory.register("alice", "something else"))
        assertEquals(first, directory.verify("alice", "correct horse"))
        assertNull(directory.verify("alice", "something else"))
    }

    @Test
    fun `each user gets their own stable id`() = runTest {
        val alice = directory.register("alice", "same password")!!
        val bob = directory.register("bob", "same password")!!

        assertNotEquals(alice.id, bob.id)
        assertEquals(alice, directory.verify("alice", "same password"))
        assertEquals(bob, directory.verify("bob", "same password"))
    }

    @Test
    fun `an unknown username still costs one key derivation`() = runTest {
        directory.register("alice", "correct horse")
        kdfRuns = 0

        directory.verify("bob", "correct horse")
        val unknownRuns = kdfRuns
        kdfRuns = 0
        directory.verify("alice", "wrong")

        assertEquals(1, unknownRuns)
        assertEquals(1, kdfRuns)
    }

    @Test
    fun `a user stored with another iteration count still verifies`() = runTest {
        RoomUserDirectory(database, iterations = TEST_ITERATIONS * 2).register("alice", "correct horse")

        assertNotNull(directory.verify("alice", "correct horse"))
    }

    @Test
    fun `a demo account is derived at the demo work factor and any other user at the default`() = runTest {
        val rounds = mutableListOf<Int>()
        val recording = RoomUserDirectory(
            database = database,
            iterations = DEFAULT_PBKDF2_ITERATIONS,
            derive = { password, salt, iterations ->
                rounds += iterations
                pbkdf2HmacSha256(password, salt, 1)
            },
        )

        recording.registerDemoAccount(DemoAccounts.DEMO)
        recording.register("alice", "correct horse")
        recording.verify(DemoAccounts.DEMO.username, DemoAccounts.DEMO.password)
        recording.verify("alice", "correct horse")

        assertEquals(
            listOf(
                DEMO_ACCOUNT_PBKDF2_ITERATIONS,
                DEFAULT_PBKDF2_ITERATIONS,
                DEMO_ACCOUNT_PBKDF2_ITERATIONS,
                DEFAULT_PBKDF2_ITERATIONS,
            ),
            rounds,
        )
    }

    @Test
    fun `a taken demo account is not registered again`() = runTest {
        val first = directory.registerDemoAccount(DemoAccounts.DEMO)
        kdfRuns = 0

        assertNull(directory.registerDemoAccount(DemoAccounts.DEMO))
        assertEquals(0, kdfRuns)
        assertEquals(first, directory.verify(DemoAccounts.DEMO.username, DemoAccounts.DEMO.password))
    }

    private companion object {
        // Far below the production default so the suite stays fast; the row records the count, so
        // verification honours whatever produced the hash.
        const val TEST_ITERATIONS = 1_000
    }
}
