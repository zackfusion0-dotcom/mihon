package mihon.feature.activity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.components.SourceIcon
import eu.kanade.presentation.components.AppBar
import eu.kanade.tachiyomi.source.isLocalOrStub
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MigrateMangaRoute
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ArrowForward
import mihon.icons.materialsymbols.roundedfilled.Warning
import tachiyomi.domain.source.model.Source
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.active
import tachiyomi.presentation.core.theme.header
import tachiyomi.presentation.core.util.plus

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class MigrationEntryViewModel(
    private val sourceManager: SourceManager,
) : ViewModel() {

    val state: StateFlow<MigrationEntryViewModel.State>
        field = MutableStateFlow<MigrationEntryViewModel.State>(State())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            loadSources()
        }
    }

    private suspend fun loadSources() {
        val sources = sourceManager.getAll()
            .filterNot { it.isLocalOrStub() }
            .map {
                Source(
                    id = it.id,
                    lang = it.lang,
                    name = it.name,
                    supportsLatest = false,
                    isStub = false,
                )
            }
            .sortedBy { it.name.lowercase() }
        state.update { it.copy(sources = sources) }
    }

    data class State(
        val sources: List<Source> = emptyList(),
    )
}

@Composable
fun MigrationEntryScreen(
    onNavigateToSourcePicker: () -> Unit,
) {
    val viewModel = metroViewModel<MigrationEntryViewModel>()
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(MR.strings.label_migration),
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding + PaddingValues(top = MaterialTheme.padding.medium)),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.large),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
            ) {
                Text(
                    text = "Source migration helps you move manga from one source to another while " +
                        "preserving your reading progress, categories, trackers, notes, and custom covers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(MaterialTheme.padding.medium),
                        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = MaterialSymbols.RoundedFilled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(24.dp),
                            )
                            Text(
                                text = "⚠️ Downloads from the old source will be permanently removed and " +
                                    "must be re-downloaded from the new source.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Text(
                            text = "Migration transfers: reading progress, bookmarks, categories, tracker " +
                                "data, notes, and custom covers. It does NOT transfer downloaded chapter files.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                        )
                    }
                }
            }

            Button(
                onClick = onNavigateToSourcePicker,
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.active,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Start migration",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    androidx.compose.foundation.layout.Spacer(
                        modifier = Modifier.padding(start = MaterialTheme.padding.small),
                    )
                    Icon(
                        imageVector = MaterialSymbols.AutoMirroredRounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun MigrationSourcePickerScreen() {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<MigrationEntryViewModel>()
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(MR.strings.migration_selection_prompt),
                navigateUp = navigator::pop,
            )
        },
    ) { contentPadding ->
        if (state.sources.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize())
            return@Scaffold
        }

        LazyColumn(
            contentPadding = contentPadding + topSmallPaddingValues,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            items(state.sources, key = { it.id }) { source ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navigator.push(MigrateMangaRoute(source.id)) }
                        .padding(vertical = MaterialTheme.padding.extraSmall),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(MaterialTheme.padding.medium),
                    ) {
                        SourceIcon(
                            source = source,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = source.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = MaterialSymbols.AutoMirroredRounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
