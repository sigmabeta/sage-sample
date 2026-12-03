package net.sigmabeta.sage.sample.identity.fake

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.sigmabeta.sage.sample.repository.IdentityRepository
import net.sigmabeta.sage.sample.repository.IdentityState
import net.sigmabeta.sage.sample.repository.SignInOutcome

/**
 * A scripted client-side [IdentityRepository] for tests that sit above the identity seam.
 *
 * It starts in [initial]. Every [signIn] records its credentials and answers [outcome] (or throws
 * [failure]); an accepted one moves [state] to signed in. [gate], when set, holds each attempt open
 * until the test completes it, so a test can observe the in-flight state. [signOut] always ends in
 * signed out and is counted in [signOutCalls].
 */
class FakeIdentityRepository(
    initial: IdentityState = IdentityState.SignedOut,
    var outcome: SignInOutcome = SignInOutcome.Rejected,
    var failure: Throwable? = null,
    var gate: CompletableDeferred<Unit>? = null,
) : IdentityRepository {
    val mutableState = MutableStateFlow(initial)

    override val state: StateFlow<IdentityState> = mutableState.asStateFlow()

    val signInCalls: MutableList<Pair<String, String>> = mutableListOf()

    var signOutCalls: Int = 0
        private set

    override suspend fun signIn(username: String, password: String): SignInOutcome {
        signInCalls += username to password
        gate?.await()
        failure?.let { throw it }
        val result = outcome
        if (result is SignInOutcome.Accepted) {
            mutableState.value = IdentityState.SignedIn(result.user)
        }
        return result
    }

    override suspend fun signOut() {
        signOutCalls += 1
        mutableState.value = IdentityState.SignedOut
    }
}
