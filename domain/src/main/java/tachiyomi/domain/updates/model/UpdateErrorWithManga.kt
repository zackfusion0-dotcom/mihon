package tachiyomi.domain.updates.model

import kotlin.time.Instant

data class UpdateErrorWithManga(
    val id: Long,
    val mangaId: Long,
    val sourceId: Long,
    val category: UpdateErrorCategory,
    val message: String,
    val failedAt: Instant,
    val title: String,
    val coverUrl: String?,
    val coverLastModified: Instant?,
)
