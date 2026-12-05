package tachiyomi.domain.manga.interactor

import dev.zacsweers.metro.Inject
import kotlin.comparisons.compareByDescending
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.category.repository.CategoryRepository
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaWithChapterCount
import tachiyomi.domain.manga.repository.MangaRepository

data class DuplicateScanFilter(
    val sourceId: Long? = null,
    val categoryId: Long? = null,
    val status: Long? = null,
    val genres: Set<String> = emptySet(),
)

data class DuplicateGroup(
    val primary: MangaWithChapterCount,
    val duplicates: List<MangaWithChapterCount>,
)

@Inject
class ScanDuplicates(
    private val mangaRepository: MangaRepository,
    private val categoryRepository: CategoryRepository,
) {

    suspend operator fun invoke(filter: DuplicateScanFilter): List<DuplicateGroup> {
        val allManga = mangaRepository.getFavorites()

        val filtered = allManga.filter { manga ->
            when {
                filter.sourceId != null && manga.source != filter.sourceId -> false
                filter.status != null && manga.status != filter.status -> false
                filter.genres.isNotEmpty() &&
                    (manga.genre.orEmpty().toSet().intersect(filter.genres).isEmpty()) -> false
                else -> true
            }
        }

        val categoryMappings = categoryRepository.getCategoriesByMangaIds(
            filtered.map { it.id },
        )

        val categoryFiltered = filtered.filter { manga ->
            filter.categoryId?.let { categoryId ->
                val categories = categoryMappings[manga.id] ?: emptyList()
                categories.any { it.id == categoryId }
            } != false
        }

        return groupDuplicates(categoryFiltered)
    }

    private fun groupDuplicates(manga: List<Manga>): List<DuplicateGroup> {
        val byTitle = manga.groupBy { it.title.lowercase().trim() }
        return byTitle.values
            .filter { it.size > 1 }
            .map { group ->
                val sorted = group.sortedWith(compareByDescending<Manga> { it.favoriteAt })
                val primary = sorted.first()
                val duplicates = sorted.drop(1)
                DuplicateGroup(
                    primary = MangaWithChapterCount(primary, 0),
                    duplicates = duplicates.map { MangaWithChapterCount(it, 0) },
                )
            }
            .sortedBy { it.primary.manga.title }
    }
}
