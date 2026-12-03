package net.sigmabeta.sage.sample.uitest.harness

import net.sigmabeta.sage.sample.models.ContentId
import net.sigmabeta.sage.sample.repository.User
import net.sigmabeta.sage.sample.repository.cache.FavoritesSource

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
