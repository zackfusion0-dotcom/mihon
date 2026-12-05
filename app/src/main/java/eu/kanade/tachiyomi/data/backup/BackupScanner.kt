package eu.kanade.tachiyomi.data.backup

import android.content.Context
import androidx.core.net.toUri
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

@Inject
@SingleIn(AppScope::class)
class BackupScanner(
    private val context: Context,
    private val backupFileValidator: BackupFileValidator,
) {

    suspend fun scan(
        folderUri: String,
        onProgress: (scanned: Int) -> Unit = {},
    ): ScanResult = withContext(Dispatchers.IO) {
        val root = UniFile.fromUri(context, folderUri.toUri())
        if (root == null || !root.exists() || !root.isDirectory) {
            return@withContext ScanResult.PermissionLost
        }

        val valid = mutableListOf<DetectedBackup>()
        val invalid = mutableListOf<DetectedBackup>()
        var scanned = 0

        suspend fun walk(directory: UniFile) {
            currentCoroutineContext().ensureActive()
            val children = directory.listFiles() ?: return
            for (child in children) {
                currentCoroutineContext().ensureActive()
                if (child.isDirectory) {
                    walk(child)
                } else if (child.name?.endsWith(BACKUP_EXTENSION, ignoreCase = true) == true) {
                    scanned += 1
                    val entry = DetectedBackup(
                        uri = child.uri.toString(),
                        name = child.name ?: child.uri.toString(),
                        lastModified = child.lastModified(),
                    )
                    val isValid = try {
                        backupFileValidator.validate(child.uri)
                        true
                    } catch (e: Exception) {
                        logcat(LogPriority.WARN, e) { "Skipping unreadable backup: ${entry.name}" }
                        false
                    }
                    if (isValid) valid.add(entry) else invalid.add(entry)
                    onProgress(scanned)
                }
            }
        }

        walk(root)

        ScanResult.Success(
            valid = valid.sortedByDescending { it.lastModified }.take(MAX_RESULTS),
            invalid = invalid.take(MAX_RESULTS),
        )
    }

    data class DetectedBackup(
        val uri: String,
        val name: String,
        val lastModified: Long,
    )

    sealed interface ScanResult {
        data class Success(
            val valid: List<DetectedBackup>,
            val invalid: List<DetectedBackup>,
        ) : ScanResult

        data object PermissionLost : ScanResult
    }

    companion object {
        private const val BACKUP_EXTENSION = ".tachibk"
        private const val MAX_RESULTS = 100
    }
}
