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

    val style: Int get() = MeowPrefs.themeStyle
    val isNewYear: Boolean get() = style == STYLE_NEW_YEAR
    val isGlass: Boolean get() = style == STYLE_LIQUID_GLASS
    val isOled: Boolean get() = style == STYLE_OLED

    val accent: Int
        get() = if (isNewYear) 0xFF7AD7FF.toInt() else MeowPrefs.accentColor

    val surfaceBg: Int
        get() = when (style) {
            STYLE_NEW_YEAR -> 0xF00B1C2C.toInt()
            STYLE_LIQUID_GLASS -> 0xDD141320.toInt()
            STYLE_OLED -> 0xFF000000.toInt()
            else -> 0xFF14131D.toInt()
        }

    val cardBg: Int
        get() = when (style) {
            STYLE_NEW_YEAR -> 0xFF12283D.toInt()
            STYLE_LIQUID_GLASS -> 0xCC1E1C2E.toInt()
            STYLE_OLED -> 0xFF0E0E12.toInt()
            else -> 0xFF1E1C2B.toInt()
        }

    val borderStroke: Int
        get() = when (style) {
            STYLE_NEW_YEAR -> 0x55A7E3FF
            STYLE_LIQUID_GLASS -> 0x40FFFFFF
            STYLE_OLED -> 0x22FFFFFF
            else -> 0x28FFFFFF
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
