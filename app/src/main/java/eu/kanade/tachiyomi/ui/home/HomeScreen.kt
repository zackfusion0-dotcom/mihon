package eu.kanade.tachiyomi.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import eu.kanade.presentation.util.rememberAnimatedVectorPainter
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.browse.BrowseShowExtensionsEvent
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.history.HistoryTab
import eu.kanade.tachiyomi.ui.library.LibrarySearchEvent
import eu.kanade.tachiyomi.ui.library.LibraryTab
import eu.kanade.tachiyomi.ui.more.MoreTab
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.Navigator
import mihon.core.navigation.NavigatorDisplay
import mihon.core.navigation.rememberNavigator
import mihon.presentation.core.util.isTabletUi
import soup.compose.material.motion.animation.materialFadeThroughIn
import soup.compose.material.motion.animation.materialFadeThroughOut
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.NavigationBar
import tachiyomi.presentation.core.components.material.NavigationRail
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.LocalHomeBottomInset
import tachiyomi.presentation.core.util.collectAsState
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter as rememberVectorPainter

@Serializable
sealed interface TopLevelRoute : NavKey {

    val reselectEventKey: String
        get() = "TabReselectEvent:$this"

    @Composable
    fun options(isSelected: Boolean): TabOptions

    @Serializable
    data object Library : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.animated_library)
            return TabOptions(
                title = stringResource(MR.strings.label_library),
                icon = rememberVectorPainter(image, true),
            )
        }
    }

    @Serializable
    data object Updates : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.animated_updates)
            return TabOptions(
                title = stringResource(MR.strings.label_recent_updates),
                icon = rememberVectorPainter(image, true),
            )
        }
    }

    @Serializable
    data object History : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.animated_history)
            return TabOptions(
                title = stringResource(MR.strings.label_recent_manga),
                icon = rememberVectorPainter(image, true),
            )
        }
    }

    @Serializable
    data object Browse : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            return TabOptions(
                title = stringResource(MR.strings.browse),
                icon = rememberAnimatedVectorPainter(
                    enter = AnimatedImageVector.animatedVectorResource(R.drawable.animated_browse_enter),
                    exit = AnimatedImageVector.animatedVectorResource(R.drawable.animated_browse_exit),
                    atEnd = isSelected,
                ),
            )
        }
    }

    @Serializable
    data object More : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            return TabOptions(
                title = stringResource(MR.strings.label_more),
                icon = rememberAnimatedVectorPainter(
                    enter = AnimatedImageVector.animatedVectorResource(R.drawable.animated_more_enter),
                    exit = AnimatedImageVector.animatedVectorResource(R.drawable.animated_more_exit),
                    atEnd = isSelected,
                ),
            )
        }
    }
}

@Composable
fun HomeScreen() {
    val tabNavigator = rememberNavigator(TopLevelRoute.Library)
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current
    val context = LocalContext.current
    val tabletUi = isTabletUi()
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val autoHideBottomBar by uiPreferences.autoHideBottomBar.collectAsState()
    val showLabels by uiPreferences.floatingNavBarShowLabels.collectAsState()

    var isBottomNavScrolledVisibleState = remember { mutableStateOf(true) }
    var isSelectionModeActiveState = remember { mutableStateOf(false) }

    val isBottomNavVisible =
        !isSelectionModeActiveState.value && (if (autoHideBottomBar) isBottomNavScrolledVisibleState.value else true)

    val bottomBarNestedScrollConnection = remember(autoHideBottomBar) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!autoHideBottomBar || isSelectionModeActiveState.value) return Offset.Zero
                if (available.y < -15f && isBottomNavScrolledVisibleState.value) {
                    isBottomNavScrolledVisibleState.value = false
                } else if (available.y > 15f && !isBottomNavScrolledVisibleState.value) {
                    isBottomNavScrolledVisibleState.value = true
                }
                return Offset.Zero
            }
        }
    }

    ResultEffect<ShowBottomNavEvent> {
        if (tabletUi || it.visible) {
            isBottomNavScrolledVisibleState.value = true
        } else {
            isBottomNavScrolledVisibleState.value = false
        }
        isSelectionModeActiveState.value = !it.visible
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        startBar = {
            if (tabletUi) {
                NavigationRail {
                    TABS.forEachIndexed { index, tab ->
                        HomeNavigationRailItem(tab, index, tabNavigator, showLabels)
                    }
                }
            }
        },
        bottomBar = {
            if (!tabletUi) {
                AnimatedVisibility(
                    visible = isBottomNavVisible,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp,
                    ) {
                        TABS.forEachIndexed { index, tab ->
                            HomeNavigationBarItem(tab, index, tabNavigator, showLabels)
                        }
                    }
                }
            }
        },
    ) { contentPadding ->
        val layoutDirection = LocalLayoutDirection.current
        Box(
            modifier = Modifier
                .nestedScroll(bottomBarNestedScrollConnection)
                .padding(
                    start = contentPadding.calculateStartPadding(layoutDirection),
                    top = contentPadding.calculateTopPadding(),
                    end = contentPadding.calculateEndPadding(layoutDirection),
                ),
        ) {
            CompositionLocalProvider(LocalHomeBottomInset provides contentPadding.calculateBottomPadding()) {
                NavigatorDisplay(
                    navigator = tabNavigator,
                    modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                    ),
                    transitionSpec = { spec },
                    popTransitionSpec = { spec },
                    predictivePopTransitionSpec = { spec },
                    entryProvider = entryProvider {
                        entry<TopLevelRoute.Library> {
                            LibraryTab()
                        }

                        entry<TopLevelRoute.Updates> {
                            UpdatesTab()
                        }

                        entry<TopLevelRoute.History> {
                            HistoryTab()
                        }

                        entry<TopLevelRoute.Browse> {
                            BrowseTab()
                        }

                        entry<TopLevelRoute.More> {
                            MoreTab()
                        }
                    },
                )
            }
        }
    }

    BackHandler(
        enabled = tabNavigator.current != TopLevelRoute.Library,
    ) {
        tabNavigator.replaceAll(TopLevelRoute.Library)
    }

    ResultEffect<TabEvent> {
        val route = when (it) {
            is TabEvent.Library -> {
                if (it.query != null) resultEventBus.sendResult(LibrarySearchEvent(it.query))
                TopLevelRoute.Library
            }
            TabEvent.Updates -> TopLevelRoute.Updates
            TabEvent.History -> TopLevelRoute.History
            is TabEvent.Browse -> {
                if (it.toExtensions) resultEventBus.sendResult(BrowseShowExtensionsEvent)
                TopLevelRoute.Browse
            }
            is TabEvent.More -> TopLevelRoute.More
        }
        tabNavigator.replaceAll(route)

        if (it is TabEvent.Library && it.mangaIdToOpen != null) {
            navigator.push(MangaRoute(it.mangaIdToOpen))
        }
        if (it is TabEvent.More && it.toDownloads) {
            navigator.push(DownloadQueueRoute)
        }
    }
}

@Composable
private fun HomeNavigationRailItem(
    tab: TopLevelRoute,
    index: Int,
    tabNavigator: Navigator,
    showLabels: Boolean,
) {
    val selected = tabNavigator.current == tab
    val options = tab.options(selected)
    NavigationRailItem(
        selected = selected,
        onClick = { if (!selected) tabNavigator.replaceAll(tab) },
        icon = {
            Icon(
                painter = options.icon,
                contentDescription = options.title,
            )
        },
        label = {
            if (showLabels) {
                Text(
                    text = options.title,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
    )
}

@Composable
private fun RowScope.HomeNavigationBarItem(
    tab: TopLevelRoute,
    index: Int,
    tabNavigator: Navigator,
    showLabels: Boolean,
) {
    val selected = tabNavigator.current == tab
    val options = tab.options(selected)
    val itemColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .weight(1f)
            .padding(vertical = 8.dp)
            .clip(MaterialTheme.shapes.large)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = {
                    if (!selected) {
                        tabNavigator.replaceAll(tab)
                    }
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .height(48.dp)
                .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    RoundedCornerShape(28.dp),
                )
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = options.icon,
                contentDescription = options.title,
                modifier = Modifier.size(28.dp),
            )
        }
        if (showLabels || selected) {
            Text(
                text = options.title,
                color = itemColor,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

sealed interface TabEvent {
    data class Library(val mangaIdToOpen: Long? = null, val query: String? = null) : TabEvent
    data object Updates : TabEvent
    data object History : TabEvent
    data class Browse(val toExtensions: Boolean = false) : TabEvent
    data class More(val toDownloads: Boolean) : TabEvent
}

@Suppress("ConstPropertyName")
private const val TabFadeDuration = 200

data class ShowBottomNavEvent(val visible: Boolean)

data class TabOptions(
    val title: String,
    val icon: Painter,
)

private val spec = materialFadeThroughIn(
    initialScale = 1f,
    durationMillis = TabFadeDuration,
) togetherWith materialFadeThroughOut(durationMillis = TabFadeDuration)

private val TABS: List<TopLevelRoute> = listOf(
    TopLevelRoute.Library,
    TopLevelRoute.Updates,
    TopLevelRoute.History,
    TopLevelRoute.Browse,
    TopLevelRoute.More,
)
