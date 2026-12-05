package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalAbsoluteTonalElevation
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.ln

/**
 * Visual card style applied to [Surface] when the caller does not explicitly override elevation
 * or border.
 */
enum class CardStyle {
    NONE,
    ELEVATED,
    OUTLINED,
}

/**
 * CompositionLocal providing the active [CardStyle]. Provided by [TachiyomiTheme]; defaults to
 * [CardStyle.NONE] which produces zero visual change.
 */
val LocalCardStyle = compositionLocalOf { CardStyle.NONE }

/**
 * CompositionLocal providing whether haptic feedback is enabled. Provided by [TachiyomiTheme];
 * defaults to true.
 */
val LocalHapticFeedbackEnabled = compositionLocalOf { true }

/**
 * Surface with additional onLongClick functionality.
 *
 * @see androidx.compose.material3.Surface
 */
@Composable
@NonRestartableComposable
fun Surface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(color),
    tonalElevation: Dp? = null,
    shadowElevation: Dp? = null,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val cardStyle = LocalCardStyle.current
    val effectiveTonalElevation = tonalElevation ?: when (cardStyle) {
        CardStyle.NONE -> 0.dp
        CardStyle.ELEVATED -> 1.dp
        CardStyle.OUTLINED -> 0.dp
    }
    val effectiveShadowElevation = shadowElevation ?: when (cardStyle) {
        CardStyle.NONE -> 0.dp
        CardStyle.ELEVATED -> 1.dp
        CardStyle.OUTLINED -> 0.dp
    }
    val effectiveBorder = border ?: when (cardStyle) {
        CardStyle.NONE -> null
        CardStyle.ELEVATED -> null
        CardStyle.OUTLINED -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }
    val absoluteElevation = LocalAbsoluteTonalElevation.current + effectiveTonalElevation
    CompositionLocalProvider(
        LocalContentColor provides contentColor,
        LocalAbsoluteTonalElevation provides absoluteElevation,
    ) {
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .surface(
                    shape = shape,
                    backgroundColor = surfaceColorAtElevation(
                        color = color,
                        elevation = absoluteElevation,
                    ),
                    border = effectiveBorder,
                    shadowElevation = effectiveShadowElevation,
                )
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    enabled = enabled,
                    role = Role.Button,
                    onLongClick = onLongClick,
                    onClick = onClick,
                ),
            propagateMinConstraints = true,
        ) {
            content()
        }
    }
}

/**
 * Performs haptic feedback only when [enabled] is true.
 *
 * Wraps [HapticFeedback.performHapticFeedback] so call sites can gate on the user's haptic
 * preference without importing [UiPreferences] into presentation-core.
 */
fun HapticFeedback.performHapticFeedbackIfEnabled(
    type: HapticFeedbackType,
    enabled: Boolean,
) {
    if (enabled) {
        performHapticFeedback(type)
    }
}

private fun Modifier.surface(
    shape: Shape,
    backgroundColor: Color,
    border: BorderStroke?,
    shadowElevation: Dp,
) = this
    .shadow(shadowElevation, shape, clip = false)
    .then(if (border != null) Modifier.border(border, shape) else Modifier)
    .background(color = backgroundColor, shape = shape)
    .clip(shape)

@Composable
@ReadOnlyComposable
private fun surfaceColorAtElevation(color: Color, elevation: Dp): Color {
    return if (color == MaterialTheme.colorScheme.surface) {
        MaterialTheme.colorScheme.surfaceColorAtElevation(elevation)
    } else {
        color
    }
}

private fun ColorScheme.surfaceColorAtElevation(elevation: Dp): Color {
    if (elevation == 0.dp) return surface
    val alpha = ((4.5f * ln(elevation.value + 1)) + 2f) / 100f
    return surfaceTint.copy(alpha = alpha).compositeOver(surface)
}
