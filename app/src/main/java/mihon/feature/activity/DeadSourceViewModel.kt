package mihon.feature.activity

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.interactor.GetDeadSourceLibraryManga
import tachiyomi.domain.source.service.SourceManager

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class DeadSourceViewModel(
    private val getDeadSourceLibraryManga: GetDeadSourceLibraryManga,
    private val sourceManager: SourceManager,
) : ViewModel() {

    val state: StateFlow<State>
        field = MutableStateFlow<State>(State())

    init {
        viewModelScope.launch {
            getDeadSourceLibraryManga.subscribe().collect { mangaList ->
                val rows = mangaList.map { toRow(it) }
                state.update { it.copy(rows = rows) }
            }
        }
    }

    private suspend fun toRow(manga: LibraryManga): Row {
        val source = sourceManager.get(manga.manga.source)
        return Row(
            manga = manga,
            sourceName = source?.name.orEmpty(),
            sourceId = manga.manga.source,
        )
    }

    @Immutable
    data class Row(
        val manga: LibraryManga,
        val sourceName: String,
        val sourceId: Long,
    )

    @Immutable
    data class State(
        val rows: List<Row> = emptyList(),
    )
}
