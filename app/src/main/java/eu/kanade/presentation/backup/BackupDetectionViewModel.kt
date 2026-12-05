package eu.kanade.presentation.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.tachiyomi.data.backup.BackupScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tachiyomi.domain.backup.service.BackupPreferences
import kotlin.time.Clock

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class BackupDetectionViewModel(
    private val backupScanner: BackupScanner,
    private val backupPreferences: BackupPreferences,
) : ViewModel() {

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    fun scan(folderUri: String, firstRun: Boolean) {
        _state.value = State.Scanning(0)
        viewModelScope.launch {
            val result = backupScanner.scan(folderUri) { scanned ->
                _state.value = State.Scanning(scanned)
            }
            _state.value = when (result) {
                is BackupScanner.ScanResult.Success ->
                    if (result.valid.isEmpty()) State.Empty else State.Found(result.valid, result.invalid)
                BackupScanner.ScanResult.PermissionLost -> State.PermissionLost
            }
            backupPreferences.lastScanTimestamp.set(Clock.System.now().toEpochMilliseconds())
            if (firstRun) {
                backupPreferences.hasRunFirstDetection.set(true)
            }
        }
    }

    fun rescan(folderUri: String) = scan(folderUri, firstRun = false)

    fun dismiss() {
        _state.value = State.Idle
    }

    sealed interface State {
        data object Idle : State
        data class Scanning(val scanned: Int) : State
        data class Found(
            val valid: List<BackupScanner.DetectedBackup>,
            val invalid: List<BackupScanner.DetectedBackup>,
        ) : State
        data object Empty : State
        data object PermissionLost : State
    }
}
