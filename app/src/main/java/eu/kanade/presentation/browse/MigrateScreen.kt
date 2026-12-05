package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.MigrateSourceScreen
import eu.kanade.presentation.browse.deadsources.DeadSourceScreen
import eu.kanade.tachiyomi.ui.browse.migration.sources.MigrateSourceViewModel
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.MigrateMangaRoute
import mihon.core.navigation.MigrateSearchRoute
import mihon.feature.activity.DeadSourceViewModel
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun MigrateScreen(
    contentPadding: PaddingValues,
) {
    val navigator = LocalNavigator.current
    val migrateSourceViewModel = metroViewModel<MigrateSourceViewModel>()
    val migrateSourceState by migrateSourceViewModel.state.collectAsStateWithLifecycle()

    val deadSourceViewModel = metroViewModel<DeadSourceViewModel>()
    val deadSourceState by deadSourceViewModel.state.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        val horizontalPaddingDp = 16.dp
        val verticalPaddingDp = 8.dp
        val segmentedModifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPaddingDp, vertical = verticalPaddingDp)

        MultiChoiceSegmentedButtonRow(
            modifier = segmentedModifier,
        ) {
            listOf(
                MR.strings.label_migration to 0,
                MR.strings.label_dead_sources to 1,
            ).onEachIndexed { index, (titleRes, _) ->
                SegmentedButton(
                    checked = selectedTab == index,
                    onCheckedChange = { selectedTab = index },
                    shape = SegmentedButtonDefaults.itemShape(index, 2),
                ) {
                    Text(stringResource(titleRes))
                }
            }
        }

        when (selectedTab) {
            0 -> MigrateSourceScreen(
                state = migrateSourceState,
                contentPadding = contentPadding,
                onClickItem = { source ->
                    navigator.push(MigrateMangaRoute(source.id))
                },
                onToggleSortingDirection = migrateSourceViewModel::toggleSortingDirection,
                onToggleSortingMode = migrateSourceViewModel::toggleSortingMode,
            )
            1 -> DeadSourceScreen(
                state = deadSourceState,
                contentPadding = contentPadding,
                onClickManga = { navigator.push(MangaRoute(it)) },
                onMigrate = { navigator.push(MigrateSearchRoute(it)) },
            )
        }
    }
}
