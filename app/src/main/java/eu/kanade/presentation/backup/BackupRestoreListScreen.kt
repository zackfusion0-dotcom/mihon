package eu.kanade.presentation.backup

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.hippo.unifile.UniFile
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.tachiyomi.data.backup.BackupScanner
import eu.kanade.tachiyomi.util.system.toast
import logcat.LogPriority
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.RestoreBackupRoute
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import androidx.compose.runtime.collectAsState as collectStateFlowAsState

@Composable
fun BackupRestoreListScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val appGraph = remember { context.appGraph }
    val backupPreferences = remember { appGraph.backupPreferences }
    val grantedFolder by backupPreferences.grantedBackupFolder.collectAsState()
    val viewModel = metroViewModel<BackupDetectionViewModel>()
    val state by viewModel.state.collectStateFlowAsState()

    var pendingDelete by remember { mutableStateOf<BackupScanner.DetectedBackup?>(null) }

    val pickFolder = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (e: SecurityException) {
                context.logcat(LogPriority.ERROR, e)
            }
            val folderUri = uri.toString()
            backupPreferences.grantedBackupFolder.set(folderUri)
            viewModel.rescan(folderUri)
        }
    }

    LaunchedEffect(grantedFolder) {
        if (grantedFolder.isNotBlank()) {
            viewModel.rescan(grantedFolder)
        }
    }

    Scaffold(
        topBar = {
            AppBar(
                title = stringResource(MR.strings.backup_restore_list_title),
                navigateUp = navigator::pop,
                scrollBehavior = it,
            )
        },
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (val current = state) {
                is BackupDetectionViewModel.State.Scanning -> item {
                    CircularProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                is BackupDetectionViewModel.State.Found -> items(current.valid, key = { it.uri }) { backup ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { navigator.push(RestoreBackupRoute(backup.uri)) },
                                onLongClick = { pendingDelete = backup },
                            )
                            .padding(vertical = 8.dp),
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
                is BackupDetectionViewModel.State.Empty -> item {
                    Text(stringResource(MR.strings.backup_restore_list_empty, grantedFolder))
                }
                is BackupDetectionViewModel.State.PermissionLost -> item {
                    Text(stringResource(MR.strings.backup_detection_permission_lost_hint))
                }
                BackupDetectionViewModel.State.Idle -> Unit
            }
        }
    }

    pendingDelete?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(MR.strings.backup_delete_title)) },
            text = { Text(stringResource(MR.strings.backup_delete_message, backup.name)) },
            confirmButton = {
                TextButton(onClick = {
                    val deleted = UniFile.fromUri(context, backup.uri.toUri())?.delete() == true
                    pendingDelete = null
                    if (deleted) {
                        viewModel.rescan(grantedFolder)
                    } else {
                        context.toast(MR.strings.backup_delete_error)
                    }
                }) {
                    Text(stringResource(MR.strings.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(MR.strings.action_cancel))
                }
            },
        )
    }
}
