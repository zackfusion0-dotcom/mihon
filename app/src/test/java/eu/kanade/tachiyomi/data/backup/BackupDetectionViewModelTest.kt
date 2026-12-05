package eu.kanade.tachiyomi.data.backup

import eu.kanade.presentation.backup.BackupDetectionViewModel
import eu.kanade.tachiyomi.data.backup.BackupScanner.ScanResult
import io.kotest.matchers.shouldBe
import io.mockk.arg
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.preference.Preference
import tachiyomi.domain.backup.service.BackupPreferences

@OptIn(ExperimentalCoroutinesApi::class)
class BackupDetectionViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setMain() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun resetMain() = Dispatchers.resetMain()

    private fun preferences(
        lastScan: Preference<Long> = mockk(relaxed = true),
        hasRun: Preference<Boolean> = mockk(relaxed = true),
    ): BackupPreferences {
        val prefs = mockk<BackupPreferences>(relaxed = true)
        every { prefs.lastScanTimestamp } returns lastScan
        every { prefs.hasRunFirstDetection } returns hasRun
        return prefs
    }

    @Test
    fun `successful scan maps to Found and sets hasRunFirstDetection after completion`() = runTest {
        val detected = BackupScanner.DetectedBackup(uri = "u", name = "n", lastModified = 1L)
        val scanner = mockk<BackupScanner>()
        coEvery { scanner.scan(any(), any()) } coAnswers {
            arg<(Int) -> Unit>(1).invoke(1)
            ScanResult.Success(listOf(detected), emptyList())
        }
        val hasRun = mockk<Preference<Boolean>>(relaxed = true)
        val viewModel = BackupDetectionViewModel(scanner, preferences(hasRun = hasRun))

        viewModel.scan("folder", firstRun = true)
        runCurrent()

        viewModel.state.value shouldBe BackupDetectionViewModel.State.Found(listOf(detected), emptyList())
        verify(exactly = 1) { hasRun.set(true) }
    }

    @Test
    fun `empty result maps to Empty and still marks first detection done`() = runTest {
        val scanner = mockk<BackupScanner>()
        coEvery { scanner.scan(any(), any()) } returns ScanResult.Success(emptyList(), emptyList())
        val hasRun = mockk<Preference<Boolean>>(relaxed = true)
        val viewModel = BackupDetectionViewModel(scanner, preferences(hasRun = hasRun))

        viewModel.scan("folder", firstRun = true)
        runCurrent()

        viewModel.state.value shouldBe BackupDetectionViewModel.State.Empty
        verify(exactly = 1) { hasRun.set(true) }
    }

    @Test
    fun `permission lost maps to PermissionLost and does not mark first detection done`() = runTest {
        val scanner = mockk<BackupScanner>()
        coEvery { scanner.scan(any(), any()) } returns ScanResult.PermissionLost
        val hasRun = mockk<Preference<Boolean>>(relaxed = true)
        val viewModel = BackupDetectionViewModel(scanner, preferences(hasRun = hasRun))

        viewModel.scan("folder", firstRun = true)
        runCurrent()

        viewModel.state.value shouldBe BackupDetectionViewModel.State.PermissionLost
        verify(exactly = 0) { hasRun.set(true) }
    }

    @Test
    fun `rescan does not touch hasRunFirstDetection`() = runTest {
        val scanner = mockk<BackupScanner>()
        coEvery { scanner.scan(any(), any()) } returns ScanResult.Success(
            listOf(BackupScanner.DetectedBackup("u", "n", 1L)),
            emptyList(),
        )
        val hasRun = mockk<Preference<Boolean>>(relaxed = true)
        val viewModel = BackupDetectionViewModel(scanner, preferences(hasRun = hasRun))

        viewModel.rescan("folder")
        runCurrent()

        verify(exactly = 0) { hasRun.set(any()) }
    }
}
