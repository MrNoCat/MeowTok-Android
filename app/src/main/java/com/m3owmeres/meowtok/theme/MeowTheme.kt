package com.m3owmeres.meowtok.theme

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import com.m3owmeres.meowtok.core.MeowPrefs

object MeowTheme {
    const val STYLE_DEFAULT = 0
    const val STYLE_LIQUID_GLASS = 1
    const val STYLE_OLED = 2
    const val STYLE_NEW_YEAR = 3
    const val STYLE_MATERIAL3 = 4

    val ACCENT_SWATCHES = intArrayOf(
        0xFF9B7BFF.toInt(), // Violet (MeowTok signature)
        0xFFFF6B9D.toInt(), // Sakura Pink
        0xFF5EC8FF.toInt(), // Frost Cyan
        0xFF3FE08D.toInt(), // Emerald
        0xFFFFD166.toInt(), // Warm Gold
        0xFFFF5C5C.toInt(), // Crimson
        0xFFFFFFFF.toInt()  // Pure White
    )

    val style: Int get() = MeowPrefs.themeStyle
    val isNewYear: Boolean get() = style == STYLE_NEW_YEAR
    val isGlass: Boolean get() = style == STYLE_LIQUID_GLASS
    val isOled: Boolean get() = style == STYLE_OLED

    val accent: Int
        get() = if (isNewYear) 0xFF7AD7FF.toInt() else MeowPrefs.accentColor

    val surfaceBg: Int
        get() = when (style) {
            STYLE_NEW_YEAR -> 0xF50A1A2B.toInt()
            STYLE_LIQUID_GLASS -> 0xE6141222.toInt()
            STYLE_OLED -> 0xFF000000.toInt()
            STYLE_MATERIAL3 -> 0xFF141218.toInt()
            else -> 0xFF12111B.toInt()
        }

    val cardBg: Int
        get() = when (style) {
            STYLE_NEW_YEAR -> 0xFF12283E.toInt()
            STYLE_LIQUID_GLASS -> 0xCC1E1B30.toInt()
            STYLE_OLED -> 0xFF0E0E12.toInt()
            STYLE_MATERIAL3 -> 0xFF211F26.toInt()
            else -> 0xFF1C1A28.toInt()
        }

    val borderStroke: Int
        get() = when (style) {
            STYLE_NEW_YEAR -> 0x66A7E3FF
            STYLE_LIQUID_GLASS -> 0x48FFFFFF
            STYLE_OLED -> 0x24FFFFFF
            STYLE_MATERIAL3 -> 0x30C8BFFF
            else -> 0x26FFFFFF
        }

    val textPrimary: Int get() = Color.WHITE
    val textMuted: Int get() = 0xB3FFFFFF.toInt()

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()

    fun roundedCard(ctx: Context, radiusDp: Int = 18, bg: Int = cardBg, stroke: Int = borderStroke): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(ctx, radiusDp).toFloat()
            setColor(bg)
            setStroke(dp(ctx, 1).coerceAtLeast(1), stroke)
        }
    }

    fun pill(ctx: Context, bg: Int, radiusDp: Int = 16): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(ctx, radiusDp).toFloat()
            setColor(bg)
        }
    }
}
