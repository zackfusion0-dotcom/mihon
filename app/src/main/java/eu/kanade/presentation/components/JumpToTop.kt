package eu.kanade.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.KeyboardArrowUp
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun JumpToTop(
    modifier: Modifier = Modifier,
    isVisible: Boolean,
    onClick: () -> Unit,
) {
    val scrollToTopLabel = stringResource(MR.strings.action_move_to_top)
    val fadeAlpha by animateFloatAsState(if (isVisible) 1f else 0f, label = "JumpToTopFade")
    val slideOffset by animateFloatAsState(
        targetValue = with(LocalDensity.current) { if (isVisible) 0f else 100.dp.toPx() },
        label = "JumpToTopSlide",
    )

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn() + slideInVertically { slideOffset.toInt() },
        exit = fadeOut() + slideOutVertically { slideOffset.toInt() },
    ) {
        Box(
            modifier = modifier
                .size(56.dp)
                .clip(CircleShape)
                .shadow(4.dp, CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable(onClick = onClick)
                .semantics {
                    contentDescription = scrollToTopLabel
                }
                .graphicsLayer { alpha = fadeAlpha },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.KeyboardArrowUp,
                contentDescription = scrollToTopLabel,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}