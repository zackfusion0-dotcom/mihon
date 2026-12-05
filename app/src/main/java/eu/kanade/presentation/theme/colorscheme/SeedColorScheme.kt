package eu.kanade.presentation.theme.colorscheme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.ktx.DynamicScheme
import com.materialkolor.toColorScheme
import eu.kanade.domain.ui.UiPreferences
import mihon.app.di.appGraph

internal class SeedColorScheme(context: Context) : BaseColorScheme() {

    private val seed = context.appGraph.uiPreferences.themeSeedColor.get()

    override val lightScheme
        get() = generateColorSchemeFromSeed(seed = Color(seed), dark = false)

    override val darkScheme
        get() = generateColorSchemeFromSeed(seed = Color(seed), dark = true)

    companion object {
        fun generateColorSchemeFromSeed(seed: Color, dark: Boolean): ColorScheme {
            return DynamicScheme(
                seedColor = seed,
                isDark = dark,
                specVersion = ColorSpec.SpecVersion.SPEC_2025,
                style = PaletteStyle.Expressive,
            )
                .toColorScheme(isAmoled = false)
        }
    }
}
