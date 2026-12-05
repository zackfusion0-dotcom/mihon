package tachiyomi.domain.backup.service

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore

@Inject
@SingleIn(AppScope::class)
class BackupPreferences(
    preferenceStore: PreferenceStore,
) {

    val backupInterval: Preference<Int> = preferenceStore.getInt("backup_interval", 12)

    val lastAutoBackupTimestamp: Preference<Long> = preferenceStore.getLong(
        Preference.appStateKey("last_auto_backup_timestamp"),
        0L,
    )

    val grantedBackupFolder: Preference<String> = preferenceStore.getString("granted_backup_folder", "")

    val hasRunFirstDetection: Preference<Boolean> = preferenceStore.getBoolean(
        "has_run_first_detection",
        false,
    )

    val lastScanTimestamp: Preference<Long> = preferenceStore.getLong(
        Preference.appStateKey("last_scan_timestamp"),
        0L,
    )
}
