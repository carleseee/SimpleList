package com.carlese.simplelist.app.ui.theme

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.carlese.simplelist.app.R

data class ContainerColorOption(
    val key: String,
    @StringRes val labelRes: Int,
    val light: Color,
    val dark: Color,
    /** Saturated colour used for small indicators such as the chip dots. */
    val vivid: Color
)

/**
 * Background colours for notes and indicator colours for lists/todos.
 * The main tones come from the accent palette used in Options (AppAccentColor) so
 * cards and dots match the rest of the app, with a few extra colours added.
 */
object ContainerColors {
    val options: List<ContainerColorOption> = listOf(
        ContainerColorOption("", R.string.color_default, Color.Unspecified, Color.Unspecified, Color.Unspecified),
        // Same tones as AppAccentColor (Options palette).
        ContainerColorOption("teal", R.string.color_teal, Color(0xFFCCFBF1), Color(0xFF115E59), Color(0xFF0D9488)),
        ContainerColorOption("blue", R.string.color_blue, Color(0xFFCBE5FF), Color(0xFF075985), Color(0xFF0EA5E9)),
        ContainerColorOption("green", R.string.color_green, Color(0xFFDCFCE7), Color(0xFF166534), Color(0xFF16A34A)),
        ContainerColorOption("yellow", R.string.color_yellow, Color(0xFFFEF9C3), Color(0xFF854D0E), Color(0xFFFACC15)),
        ContainerColorOption("orange", R.string.color_orange, Color(0xFFFFEDD5), Color(0xFF9A3412), Color(0xFFEA580C)),
        ContainerColorOption("red", R.string.color_red, Color(0xFFFEE2E2), Color(0xFF991B1B), Color(0xFFDC2626)),
        ContainerColorOption("pink", R.string.color_pink, Color(0xFFFCE7F3), Color(0xFF9D174D), Color(0xFFDB2777)),
        ContainerColorOption("purple", R.string.color_purple, Color(0xFFF3E8FF), Color(0xFF6B21A8), Color(0xFF7C3AED)),
        // Extra tones beyond the Options palette.
        ContainerColorOption("mint", R.string.color_mint, Color(0xFFCFFAFE), Color(0xFF155E75), Color(0xFF06B6D4)),
        ContainerColorOption("lime", R.string.color_lime, Color(0xFFECFCCB), Color(0xFF3F6212), Color(0xFF65A30D)),
        ContainerColorOption("sand", R.string.color_sand, Color(0xFFF5E6C8), Color(0xFF4A3A1F), Color(0xFFC2873B)),
        ContainerColorOption("gray", R.string.color_gray, Color(0xFFE4E4E7), Color(0xFF27272A), Color(0xFF18181B))
    )

    private val byKey: Map<String, ContainerColorOption> = options.associateBy { it.key }

    fun optionFor(key: String?): ContainerColorOption =
        byKey[key].takeIf { !key.isNullOrBlank() } ?: options.first()

    /** Resolves a container colour for the current light/dark theme, or [fallback] for the default. */
    @Composable
    fun colorFor(key: String?, fallback: Color): Color {
        val option = key?.let { byKey[it] } ?: return fallback
        if (option.key.isEmpty()) return fallback
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        return if (isDark) option.dark else option.light
    }

    /** Strong, saturated colour for small dots/badges; [fallback] for lists without a colour. */
    fun dotColorFor(key: String?, fallback: Color): Color {
        val option = key?.let { byKey[it] } ?: return fallback
        if (option.key.isEmpty()) return fallback
        return option.vivid
    }
}
