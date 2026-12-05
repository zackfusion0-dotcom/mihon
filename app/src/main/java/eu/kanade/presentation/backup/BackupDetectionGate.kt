package eu.kanade.presentation.backup

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.hippo.unifile.UniFile
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.tachiyomi.util.system.launchOrToast
import logcat.LogPriority
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.RestoreBackupRoute
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.util.system.logcat
import tachiyomi.presentation.core.util.collectAsState
import androidx.compose.runtime.collectAsState as collectStateFlowAsState

@Composable
fun BackupDetectionGate(onboardingPref: Preference<Boolean>) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val appGraph = remember { context.appGraph }
    val backupPreferences = remember { appGraph.backupPreferences }
    val grantedFolder by backupPreferences.grantedBackupFolder.collectAsState()
    val hasRun by backupPreferences.hasRunFirstDetection.collectAsState()
    val onboardingComplete by onboardingPref.collectAsState()
    val viewModel = metroViewModel<BackupDetectionViewModel>()
    val state by viewModel.state.collectStateFlowAsState()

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
            val previousFolder = backupPreferences.grantedBackupFolder.get()
            backupPreferences.grantedBackupFolder.set(folderUri)
            // Same URI re-granted (e.g. after permission loss) does not change the
            // pref, so the reactive effect below will not re-run; scan explicitly.
            if (folderUri == previousFolder) {
                viewModel.scan(folderUri, firstRun = !hasRun)
            }
        }
    }

    LaunchedEffect(onboardingComplete, grantedFolder, hasRun) {
        if (onboardingComplete && grantedFolder.isNotBlank() && !hasRun) {
            viewModel.scan(grantedFolder, firstRun = true)
        }
    }

    // First install: no folder granted yet, so the startup grant step is this prompt.
    // Once the user picks a folder the effect above scans it in the same session.
    LaunchedEffect(onboardingComplete, grantedFolder, hasRun) {
        if (onboardingComplete && grantedFolder.isBlank() && !hasRun) {
            pickFolder.launchOrToast(context, null)
        }
    }

    val folderName = remember(grantedFolder) {
        grantedFolder.takeIf { it.isNotBlank() }?.let { uri ->
            UniFile.fromUri(context, uri.toUri())?.name ?: uri
        } ?: ""
    }

    BackupDetectionDialog(
        state = state,
        folderName = folderName,
        onPick = { uri ->
            viewModel.dismiss()
            navigator.push(RestoreBackupRoute(uri))
        },
        onDismiss = { viewModel.dismiss() },
        onRequestGrant = { pickFolder.launchOrToast(context, null) },
    )
}
