package eu.kanade.tachiyomi.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.UpIcon
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Keep
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.performHapticFeedbackIfEnabled
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen

@Composable
fun ArchiveScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val haptic = LocalHapticFeedback.current
    val hapticEnabled = context.appGraph.uiPreferences.themeHapticFeedback.get()
    val viewModel = metroViewModel<LibraryViewModel>()

    val archivedManga by viewModel.archivedManga.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(MR.strings.title_archive)) },
                navigationIcon = {
                    IconButton(onClick = navigator::pop) {
                        UpIcon()
                    }
                },
            )
        },
    ) { contentPadding ->
        if (archivedManga.isEmpty()) {
            EmptyScreen(
                stringRes = MR.strings.information_empty_archive,
                modifier = Modifier.padding(contentPadding),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
            ) {
                items(
                    items = archivedManga,
                    key = { it.id },
                ) { manga ->
                    ArchivedMangaItem(
                        manga = manga,
                        onRestore = {
                            viewModel.unarchiveManga(manga)
                            haptic.performHapticFeedbackIfEnabled(HapticFeedbackType.LongPress, hapticEnabled)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchivedMangaItem(
    manga: Manga,
    onRestore: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRestore)
            .padding(vertical = 8.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MaterialSymbols.Rounded.Keep,
            contentDescription = stringResource(MR.strings.label_archived),
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = manga.title,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onRestore) {
            Text(text = stringResource(MR.strings.action_restore))
        }
    }
}
