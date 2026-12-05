package eu.kanade.presentation.browse.deadsources

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.manga.components.DotSeparatorText
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.presentation.util.relativeTimeSpanString
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.MigrateSearchRoute
import mihon.feature.activity.DeadSourceViewModel
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.util.secondaryItemAlpha
import tachiyomi.domain.manga.model.MangaCover as MangaCoverModel

@Composable
fun DeadSourceScreen(
    state: DeadSourceViewModel.State,
    contentPadding: PaddingValues,
    onClickManga: (Long) -> Unit,
    onMigrate: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        when {
            state.rows.isEmpty() -> EmptyScreen(
                stringRes = MR.strings.dead_sources_empty,
                modifier = Modifier.fillMaxSize(),
            )
            else -> FastScrollLazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding,
            ) {
                items(
                    items = state.rows,
                    key = { "dead-${it.manga.id}" },
                ) { row ->
                    DeadSourceRow(
                        row = row,
                        modifier = Modifier.padding(vertical = 4.dp),
                        onClickManga = onClickManga,
                        onMigrate = onMigrate,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeadSourceRow(
    row: DeadSourceViewModel.Row,
    onClickManga: (Long) -> Unit,
    onMigrate: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val manga = row.manga.manga
    Card(
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = MaterialTheme.padding.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MangaCover.Square(
                modifier = Modifier
                    .padding(vertical = 6.dp)
                    .size(48.dp)
                    .clickable { onClickManga(manga.id) },
                data = MangaCoverModel(
                    mangaId = manga.id,
                    sourceId = manga.source,
                    isMangaFavorite = manga.favorite,
                    url = manga.thumbnailUrl,
                    lastModified = manga.coverLastModified,
                ),
                onClick = { onClickManga(manga.id) },
            )

            Column(
                modifier = Modifier
                    .padding(horizontal = MaterialTheme.padding.medium)
                    .weight(1f),
            ) {
                Text(
                    text = manga.title,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodyMedium,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onClickManga(manga.id) },
                )

                Row(
                    modifier = Modifier.secondaryItemAlpha(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val sourceDisplay = if (row.sourceName.isBlank()) {
                        stringResource(MR.strings.dead_sources_source_with_id, row.sourceId)
                    } else {
                        row.sourceName
                    }
                    Text(
                        text = sourceDisplay,
                        maxLines = 1,
                        style = MaterialTheme.typography.bodySmall,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(weight = 1f, fill = false),
                    )
                    DotSeparatorText()
                    Text(
                        text = row.manga.latestUpload
                            ?.let { relativeTimeSpanString(it.toEpochMilliseconds()) }
                            ?: stringResource(MR.strings.migrationListScreen_unknownLatestChapter),
                        maxLines = 1,
                        style = MaterialTheme.typography.bodySmall,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.secondaryItemAlpha(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${row.manga.totalChapters} ${stringResource(MR.strings.chapters)}",
                        maxLines = 1,
                        style = MaterialTheme.typography.bodySmall,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(weight = 1f, fill = false),
                    )
                    DotSeparatorText()
                    Text(
                        text = "${row.manga.unreadCount} ${stringResource(MR.strings.unread)}",
                        maxLines = 1,
                        style = MaterialTheme.typography.bodySmall,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = stringResource(MR.strings.dead_sources_status),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Column(
                modifier = Modifier.padding(end = MaterialTheme.padding.medium),
                horizontalAlignment = Alignment.End,
            ) {
                TextButton(
                    onClick = { onClickManga(manga.id) },
                ) {
                    Text(text = stringResource(MR.strings.dead_sources_action_open))
                }
                TextButton(
                    onClick = { onMigrate(manga.id) },
                ) {
                    Text(text = stringResource(MR.strings.dead_sources_action_migrate))
                }
            }
        }
    }
}
