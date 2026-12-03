package net.sigmabeta.sage.sample.uitest.harness

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.sigmabeta.sage.sample.models.ContentId
import net.sigmabeta.sage.sample.repository.IdentityRepository
import net.sigmabeta.sage.sample.repository.IdentityState
import net.sigmabeta.sage.sample.repository.SignInOutcome
import net.sigmabeta.sage.sample.repository.User
import net.sigmabeta.sage.sample.repository.cache.FavoritesSource

/**
 * An [IdentityRepository] that is already signed in as [user], so the shell opens on its tabs
 * rather than Login. Signing in again accepts any credentials; signing out works as the real one.
 */
class FakeIdentityRepository(
    private val user: User = User(id = "user-1", username = "demo"),
) : IdentityRepository {
    private val mutableState = MutableStateFlow<IdentityState>(IdentityState.SignedIn(user))
    override val state: StateFlow<IdentityState> = mutableState.asStateFlow()

    override suspend fun signIn(username: String, password: String): SignInOutcome {
        mutableState.value = IdentityState.SignedIn(user)
        return SignInOutcome.Accepted(user)
    }

    override suspend fun signOut() {
        mutableState.value = IdentityState.SignedOut
    }
}

/** A [FavoritesSource] in memory, keyed by User id. */
class InMemoryFavoritesSource : FavoritesSource {
    private val lock = Any()
    private val byUser = mutableMapOf<String, MutableSet<ContentId>>()

    override suspend fun load(user: User): Set<ContentId> = synchronized(lock) {
        byUser[user.id].orEmpty().toSet()
    }

    override suspend fun set(user: User, contentId: ContentId, favorite: Boolean) {
        synchronized(lock) {
            val ids = byUser.getOrPut(user.id) { linkedSetOf() }
            if (favorite) ids += contentId else ids -= contentId
        }
    }
}
