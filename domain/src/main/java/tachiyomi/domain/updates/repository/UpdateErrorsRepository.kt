package tachiyomi.domain.updates.repository

import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.updates.model.UpdateErrorCategory
import tachiyomi.domain.updates.model.UpdateErrorWithManga
import kotlin.time.Instant

interface UpdateErrorsRepository {

    fun subscribeAll(limit: Long): Flow<List<UpdateErrorWithManga>>

    fun subscribeCount(): Flow<Long>

    suspend fun clear()

    suspend fun deleteByMangaId(mangaId: Long)

    suspend fun deleteBySourceId(sourceId: Long)

    fun getErrorsBySourceId(sourceId: Long): List<UpdateErrorWithManga>

    suspend fun insert(
        mangaId: Long,
        sourceId: Long,
        category: UpdateErrorCategory,
        message: String,
        failedAt: Instant,
    )
}
