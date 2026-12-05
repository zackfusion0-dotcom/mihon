package tachiyomi.domain.manga.interactor

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.repository.MangaRepository
import tachiyomi.domain.source.model.StubSource
import tachiyomi.domain.source.service.SourceManager

@Inject
class GetDeadSourceLibraryManga(
    private val mangaRepository: MangaRepository,
    private val sourceManager: SourceManager,
) {

    fun subscribe(): Flow<List<LibraryManga>> {
        return mangaRepository.getLibraryMangaAsFlow()
            .flatMapLatest { mangaList ->
                flow {
                    emit(
                        mangaList.filter { manga ->
                            val source = sourceManager.get(manga.manga.source)
                            source == null || source is StubSource
                        },
                    )
                }
            }
    }
}
