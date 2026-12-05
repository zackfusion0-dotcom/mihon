package mihon.feature.activity

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.activity.UpdateErrorsScreenContent
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.components.TabbedScreen
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.MigrateSearchRoute
import mihon.feature.activity.UpdateErrorsViewModel
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DeleteSweep
import mihon.icons.materialsymbols.rounded.FilterList
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.active

@Composable
fun ActivityScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current

    val errorsViewModel = metroViewModel<UpdateErrorsViewModel>()
    val errorsState by errorsViewModel.state.collectAsStateWithLifecycle()
    val showClearAllDialog by errorsViewModel.showClearAllDialog.collectAsStateWithLifecycle()

    val tabs = buildList {
        add(
            TabContent(
                titleRes = MR.strings.label_update_errors,
                title = if (errorsState.count > 0) {
                    stringResource(MR.strings.label_update_errors_with_count, errorsState.count)
                } else {
                    stringResource(MR.strings.label_update_errors)
                },
                actions = buildList {
                    if (errorsState.count > 0) {
                        add(
                            AppBar.Action(
                                title = stringResource(MR.strings.update_errors_clear_all),
                                icon = MaterialSymbols.Rounded.DeleteSweep,
                                onClick = errorsViewModel::showClearAllDialog,
                            ),
                        )
                    }
                },
            ) { contentPadding: PaddingValues, _ ->
                UpdateErrorsScreenContent(
                    state = errorsState,
                    contentPadding = contentPadding,
                    onFilter = errorsViewModel::setFilter,
                    onClickManga = { navigator.push(MangaRoute(it)) },
                    onMigrate = { navigator.push(MigrateSearchRoute(it)) },
                    onClearManga = errorsViewModel::clearMangaErrors,
                    showClearAllDialog = showClearAllDialog,
                    onClearAll = errorsViewModel::clearAll,
                    onDismissClearAll = errorsViewModel::dismissClearAllDialog,
                )
            },
        )
    }

    TabbedScreen(
        titleRes = MR.strings.label_activity,
        tabs = tabs,
    )
}
