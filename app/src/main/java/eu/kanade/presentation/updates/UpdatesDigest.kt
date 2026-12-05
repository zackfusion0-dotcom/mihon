package eu.kanade.presentation.updates

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.manga.components.ChapterDownloadIndicator
import eu.kanade.presentation.manga.components.DotSeparatorText
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.tachiyomi.data.download.model.Download
import eu.kanade.tachiyomi.ui.updates.UpdatesItem
import eu.kanade.tachiyomi.util.lang.toLocalDate
import kotlinx.datetime.daysUntil
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.roundedfilled.Circle
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.ListGroupHeader
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import kotlin.time.Clock
import kotlin.time.Instant
import tachiyomi.domain.manga.model.MangaCover as DomainMangaCover

private enum class DigestBucket {
    TODAY,
    YESTERDAY,
    THIS_WEEK,
    OLDER,
}

private data class DigestEntry(
    val mangaId: Long,
    val title: String,
    val cover: DomainMangaCover,
    val newChapterCount: Int,
    val latestChapter: String,
    val mostRecent: Instant,
    val bucket: DigestBucket,
    val read: Boolean,
    val downloadStateProvider: () -> Download.State,
    val downloadProgressProvider: () -> Int,
)

private fun bucketFor(days: Int): DigestBucket = when (days) {
    0 -> DigestBucket.TODAY
    1 -> DigestBucket.YESTERDAY
    in 2..7 -> DigestBucket.THIS_WEEK
    else -> DigestBucket.OLDER
}

private fun buildDigest(
    items: List<UpdatesItem>,
    now: Instant,
): List<Pair<DigestBucket, List<DigestEntry>>> {
    val today = now.toLocalDate()
    val entries = items
        .groupBy { it.update.mangaId }
        .mapNotNull { (mangaId, mangaItems) ->
            val latest = mangaItems.first()
            val days = latest.update.dateFetch.toLocalDate().daysUntil(today)
            if (days > 30) {
                null
            } else {
                DigestEntry(
                    mangaId = mangaId,
                    title = latest.update.mangaTitle,
                    cover = latest.update.coverData,
                    newChapterCount = mangaItems.size,
                    latestChapter = latest.update.chapterName,
                    mostRecent = latest.update.dateFetch,
                    bucket = bucketFor(days),
                    read = latest.update.read,
                    downloadStateProvider = latest.downloadStateProvider,
                    downloadProgressProvider = latest.downloadProgressProvider,
                )
            }
        }
    return DigestBucket.entries
        .map { bucket -> bucket to entries.filter { it.bucket == bucket } }
        .filter { it.second.isNotEmpty() }
}

@Composable
fun UpdateDigestList(
    items: List<UpdatesItem>,
    contentPadding: PaddingValues,
    onClickManga: (UpdatesItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val digest = remember(items) { buildDigest(items, Clock.System.now()) }
    if (digest.isEmpty()) {
        EmptyScreen(
            stringRes = MR.strings.information_no_recent,
            modifier = modifier.padding(contentPadding),
        )
        return
    }

    val itemsByManga = remember(items) { items.groupBy { it.update.mangaId } }

    FastScrollLazyColumn(
        contentPadding = contentPadding,
        modifier = modifier.fillMaxSize(),
    ) {
        digest.forEach { (bucket, entries) ->
            item {
                ListGroupHeader(text = stringResource(bucketLabelRes(bucket)))
            }
            items(entries, key = { it.mangaId }) { entry ->
                DigestRow(
                    entry = entry,
                    onClick = { onClickManga(itemsByManga.getValue(entry.mangaId).first()) },
                )
            }
        }
    }
}

@Composable
private fun DigestRow(
    entry: DigestEntry,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MangaCover.Square(
            modifier = Modifier
                .padding(vertical = 6.dp)
                .fillMaxHeight(),
            data = entry.cover,
            onClick = onClick,
        )

        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .weight(1f),
        ) {
            Text(
                text = entry.title,
                maxLines = 1,
                style = MaterialTheme.typography.bodyMedium,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!entry.read) {
                    Icon(
                        imageVector = MaterialSymbols.RoundedFilled.Circle,
                        contentDescription = stringResource(MR.strings.unread),
                        modifier = Modifier
                            .height(8.dp)
                            .padding(end = 4.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = stringResource(MR.strings.label_new_chapters_count, entry.newChapterCount),
                    maxLines = 1,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    overflow = TextOverflow.Ellipsis,
                )
                DotSeparatorText()
                Text(
                    text = entry.latestChapter,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        ChapterDownloadIndicator(
            enabled = false,
            downloadStateProvider = entry.downloadStateProvider,
            downloadProgressProvider = entry.downloadProgressProvider,
            onClick = { },
            modifier = Modifier.padding(start = 4.dp),
        )

        Text(
            text = relativeDateText(entry.mostRecent),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(72.dp),
        )
    }
}

private fun bucketLabelRes(bucket: DigestBucket) = when (bucket) {
    DigestBucket.TODAY -> MR.strings.label_digest_today
    DigestBucket.YESTERDAY -> MR.strings.label_digest_yesterday
    DigestBucket.THIS_WEEK -> MR.strings.label_digest_this_week
    DigestBucket.OLDER -> MR.strings.label_digest_older
}
