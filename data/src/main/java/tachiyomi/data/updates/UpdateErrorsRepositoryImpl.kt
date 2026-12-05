package tachiyomi.data.updates

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import tachiyomi.data.Database
import tachiyomi.data.subscribeToList
import tachiyomi.data.subscribeToOne
import tachiyomi.domain.updates.model.UpdateErrorCategory
import tachiyomi.domain.updates.model.UpdateErrorWithManga
import tachiyomi.domain.updates.repository.UpdateErrorsRepository
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class UpdateErrorsRepositoryImpl(
    private val database: Database,
) : UpdateErrorsRepository {

    override fun subscribeAll(limit: Long): Flow<List<UpdateErrorWithManga>> {
        return database.updateErrorQueries
            .getRecent(limit = limit, mapper = ::mapError)
            .subscribeToList()
    }

    override fun subscribeCount(): Flow<Long> {
        return database.updateErrorQueries.count().subscribeToOne()
    }

    override suspend fun clear() {
        database.updateErrorQueries.clear()
    }

    override suspend fun deleteByMangaId(mangaId: Long) {
        database.updateErrorQueries.deleteByMangaId(mangaId = mangaId)
    }

    override suspend fun deleteBySourceId(sourceId: Long) {
        database.updateErrorQueries.deleteBySourceId(sourceId = sourceId)
    }

    override fun getErrorsBySourceId(sourceId: Long): List<UpdateErrorWithManga> {
        return database.updateErrorQueries
            .getErrorsBySourceId(sourceId = sourceId, mapper = ::mapError)
            .executeAsList()
    }

    override suspend fun insert(
        mangaId: Long,
        sourceId: Long,
        category: UpdateErrorCategory,
        message: String,
        failedAt: Instant,
    ) {
        database.updateErrorQueries.insert(
            mangaId = mangaId,
            sourceId = sourceId,
            category = category.ordinal.toLong(),
            message = message,
            failedAt = failedAt,
        )
    }

    private fun mapError(
        id: Long,
        mangaId: Long,
        sourceId: Long,
        category: Long,
        message: String,
        failedAt: Instant,
        title: String,
        coverUrl: String?,
        coverLastModified: Instant?,
    ): UpdateErrorWithManga {
        return UpdateErrorWithManga(
            id = id,
            mangaId = mangaId,
            sourceId = sourceId,
            category = UpdateErrorCategory.entries[category.toInt()],
            message = message,
            failedAt = failedAt,
            title = title,
            coverUrl = coverUrl,
            coverLastModified = coverLastModified,
        )
    }
}
