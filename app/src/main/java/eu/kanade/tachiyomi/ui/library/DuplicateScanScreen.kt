package eu.kanade.tachiyomi.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.UpIcon
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ArrowDownward
import mihon.icons.materialsymbols.rounded.ArrowUpward
import tachiyomi.domain.category.interactor.GetCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.manga.interactor.DuplicateGroup
import tachiyomi.domain.manga.interactor.DuplicateScanFilter
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaWithChapterCount
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.performHapticFeedbackIfEnabled
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen

@Composable
fun DuplicateScanScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val haptic = LocalHapticFeedback.current
    val hapticEnabled = context.appGraph.uiPreferences.themeHapticFeedback.get()
    val scope = rememberCoroutineScope()
    val viewModel = metroViewModel<LibraryViewModel>()
    val sourceManager: SourceManager = context.appGraph.sourceManager
    val getCategories: GetCategories = context.appGraph.getCategories

    val sources by sourceManager.sources.collectAsStateWithLifecycle(initialValue = emptyList<Source>())
    val categories by getCategories
        .subscribe()
        .collectAsStateWithLifecycle(initialValue = emptyList<Category>())
    val duplicateScanState by viewModel.duplicateScanState.collectAsStateWithLifecycle()

    var selectedSource by remember { mutableStateOf<Source?>(null) }
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var selectedStatus by remember { mutableStateOf<Long?>(null) }
    var expandedSource by remember { mutableStateOf(false) }
    var expandedCategory by remember { mutableStateOf(false) }
    var expandedStatus by remember { mutableStateOf(false) }
    var dismissedGroupIds by remember { mutableStateOf(emptySet<Long>()) }

    val isScanning = duplicateScanState is LibraryViewModel.DuplicateScanState.Scanning
    val groups = (duplicateScanState as? LibraryViewModel.DuplicateScanState.Results)?.groups
    val scanError = (duplicateScanState as? LibraryViewModel.DuplicateScanState.Error)?.message

    val statusOptions = listOf(
        SManga.ONGOING.toLong() to MR.strings.ongoing,
        SManga.COMPLETED.toLong() to MR.strings.completed,
        SManga.ON_HIATUS.toLong() to MR.strings.on_hiatus,
        SManga.CANCELLED.toLong() to MR.strings.cancelled,
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(MR.strings.title_scan_duplicates)) },
                navigationIcon = {
                    IconButton(onClick = navigator::pop) {
                        UpIcon()
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(MR.strings.label_scan_duplicates_desc),
                style = MaterialTheme.typography.bodyMedium,
            )

            FilterChipRow(
                label = stringResource(MR.strings.label_source),
                value = selectedSource?.name ?: stringResource(MR.strings.label_all),
                expanded = expandedSource,
                onToggle = { expandedSource = !expandedSource },
                onOptionSelected = { source: Source ->
                    selectedSource = source
                    expandedSource = false
                },
                options = sources.map { it.name to it },
                onDismissRequest = { expandedSource = false },
            )

            FilterChipRow(
                label = stringResource(MR.strings.label_category),
                value = selectedCategory?.name ?: stringResource(MR.strings.label_all),
                expanded = expandedCategory,
                onToggle = { expandedCategory = !expandedCategory },
                onOptionSelected = { category: Category ->
                    selectedCategory = category
                    expandedCategory = false
                },
                options = categories.map { it.name to it },
                onDismissRequest = { expandedCategory = false },
            )

            FilterChipRow(
                label = stringResource(MR.strings.label_status),
                value = selectedStatus?.let { id ->
                    statusOptions.firstOrNull { it.first == id }?.second?.let { stringResource(it) }
                } ?: stringResource(MR.strings.label_all),
                expanded = expandedStatus,
                onToggle = { expandedStatus = !expandedStatus },
                onOptionSelected = { id: Long ->
                    selectedStatus = id
                    expandedStatus = false
                },
                options = statusOptions.map { (id, res) -> stringResource(res) to id },
                onDismissRequest = { expandedStatus = false },
            )

            Button(
                onClick = {
                    if (isScanning) return@Button
                    val filter = DuplicateScanFilter(
                        sourceId = selectedSource?.id,
                        categoryId = selectedCategory?.id,
                        status = selectedStatus,
                    )
                    scope.launch {
                        viewModel.scanDuplicates(filter)
                    }
                },
                enabled = !isScanning,
            ) {
                Text(
                    text = stringResource(
                        if (isScanning) MR.strings.action_scanning else MR.strings.action_scan_duplicates,
                    ),
                )
            }

            if (isScanning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (duplicateScanState is LibraryViewModel.DuplicateScanState.Error) {
                Text(
                    text = scanError?.takeIf { it.isNotBlank() }
                        ?: stringResource(MR.strings.error_scan_failed),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.error,
                    ),
                )
            }

            groups?.let { dupGroups ->
                val visibleGroups = dupGroups.filter { group ->
                    group.primary.manga.id !in dismissedGroupIds
                }
                if (visibleGroups.isEmpty()) {
                    EmptyScreen(stringResource(MR.strings.information_no_duplicates_found))
                } else {
                    Text(
                        text = stringResource(MR.strings.label_duplicate_groups, visibleGroups.size),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(items = visibleGroups, key = { it.primary.manga.id }) { group: DuplicateGroup ->
                            DuplicateGroupCard(
                                group = group,
                                onArchiveDuplicates = { toArchive ->
                                    scope.launch {
                                        toArchive.forEach { manga ->
                                            viewModel.archiveManga(manga)
                                        }
                                    }
                                    haptic.performHapticFeedbackIfEnabled(HapticFeedbackType.LongPress, hapticEnabled)
                                    dismissedGroupIds += group.primary.manga.id
                                },
                                onDismissGroup = {
                                    dismissedGroupIds += group.primary.manga.id
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> FilterChipRow(
    label: String,
    value: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOptionSelected: (T) -> Unit,
    options: List<Pair<String, T>>,
    onDismissRequest: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = if (expanded) MaterialSymbols.Rounded.ArrowUpward else MaterialSymbols.Rounded.ArrowDownward,
            contentDescription = null,
        )
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
    ) {
        options.forEach { (labelText, optionValue) ->
            DropdownMenuItem(
                text = { Text(text = labelText) },
                onClick = { onOptionSelected(optionValue) },
            )
        }
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateGroup,
    onArchiveDuplicates: (List<Manga>) -> Unit,
    onDismissGroup: () -> Unit,
) {
    var selectedDuplicates by remember { mutableStateOf(emptySet<Long>()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = group.primary.manga.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismissGroup) {
                Text(text = stringResource(MR.strings.action_dismiss))
            }
        }
        Text(
            text = stringResource(MR.strings.label_keep_manga),
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            ),
        )
        MangaRow(
            manga = group.primary.manga,
            selected = false,
            onSelectedChange = {},
        )
        Text(
            text = stringResource(MR.strings.label_duplicate_manga),
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            ),
        )
        group.duplicates.forEach { duplicate: MangaWithChapterCount ->
            MangaRow(
                manga = duplicate.manga,
                selected = duplicate.manga.id in selectedDuplicates,
                onSelectedChange = { selected ->
                    selectedDuplicates = if (selected) {
                        selectedDuplicates + duplicate.manga.id
                    } else {
                        selectedDuplicates - duplicate.manga.id
                    }
                },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = {
                    val toArchive = group.duplicates.filter { it.manga.id in selectedDuplicates }
                    if (toArchive.isNotEmpty()) {
                        onArchiveDuplicates(toArchive.map { it.manga })
                    }
                },
                enabled = selectedDuplicates.isNotEmpty(),
            ) {
                Text(text = stringResource(MR.strings.action_archive_duplicates))
            }
        }
    }
}

@Composable
private fun MangaRow(
    manga: Manga,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = { onSelectedChange(!selected) }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = selected,
            onCheckedChange = { onSelectedChange(it) },
        )
        Text(
            text = manga.title,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
