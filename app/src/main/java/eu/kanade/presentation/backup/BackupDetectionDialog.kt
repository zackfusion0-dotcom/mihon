package eu.kanade.presentation.backup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.backup.BackupScanner
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun BackupDetectionDialog(
    state: BackupDetectionViewModel.State,
    folderName: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    onRequestGrant: () -> Unit,
) {
    if (state is BackupDetectionViewModel.State.Idle) return

    val title = when (state) {
        is BackupDetectionViewModel.State.Found ->
            stringResource(MR.strings.backup_detection_found_title, state.valid.size, folderName)
        is BackupDetectionViewModel.State.Empty ->
            stringResource(MR.strings.backup_detection_empty, folderName)
        is BackupDetectionViewModel.State.PermissionLost ->
            stringResource(MR.strings.backup_detection_permission_lost)
        is BackupDetectionViewModel.State.Scanning ->
            stringResource(MR.strings.backup_detection_scanning)
        BackupDetectionViewModel.State.Idle -> ""
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            when (state) {
                is BackupDetectionViewModel.State.Scanning -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(stringResource(MR.strings.backup_detection_scanning_progress, state.scanned))
                    }
                }
                is BackupDetectionViewModel.State.Found -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.valid, key = { it.uri }) { backup ->
                            BackupRow(backup = backup, onClick = { onPick(backup.uri) })
                        }
                    }
                }
                is BackupDetectionViewModel.State.Empty -> {
                    Text(stringResource(MR.strings.backup_detection_empty_hint))
                }
                is BackupDetectionViewModel.State.PermissionLost -> {
                    Text(stringResource(MR.strings.backup_detection_permission_lost_hint))
                }
                BackupDetectionViewModel.State.Idle -> Unit
            }
        },
        confirmButton = {
            if (state is BackupDetectionViewModel.State.PermissionLost) {
                TextButton(onClick = onRequestGrant) {
                    Text(stringResource(MR.strings.backup_detection_grant_folder))
                }
            }
            TextButton(onClick = onDismiss) {
                Text(stringResource(MR.strings.action_dismiss))
            }
        },
        dismissButton = null,
    )
}

@Composable
private fun BackupRow(backup: BackupScanner.DetectedBackup, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = backup.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = formatDate(backup.lastModified),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal val dateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())

internal fun formatDate(epochMillis: Long): String =
    dateFormatter.format(Instant.ofEpochMilli(epochMillis))
