package com.m3owmeres.meowtok.theme

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import com.m3owmeres.meowtok.core.MeowAssets
import com.m3owmeres.meowtok.core.MeowPrefs

/**
 * Exact 1-to-1 port of iOS MeowTok's CLDTheme.m + CLDNewYearTheme.x design system:
 * - 4 Design Systems: MeowTok (rounded M3), Liquid Glass, Nothing UI, New Year
 * - 6 Exact iOS Accent Token Sets: Cloud (Lavender), Green, Purple, Blue, Amber, Graphite
 * - 3 Exact iOS New Year Winter Palettes: Ёлка и золото, Морозная сказка, Рождественский бархат
 */
object MeowTheme {
    const val DESIGN_MEOWTOK = 0
    const val DESIGN_GLASS = 1
    const val DESIGN_NOTHING = 2
    const val DESIGN_NEW_YEAR = 3

    data class AccentTokens(
        val name: String,
        val accentBright: Int,
        val pillBg: Int,
        val pillFg: Int,
        val bg0: Int,
        val surface: Int,
        val surface2: Int,
        val textPrimary: Int = 0xFFECF3EE.toInt(),
        val textMuted: Int = 0xFF9FB2A6.toInt()
    )

    // Exact hex tables from iOS CLDTheme.m lines 58-66
    val ACCENT_PRESETS = listOf(
        AccentTokens("Лаванда", 0xFFA78BFA.toInt(), 0xFFD8B4FE.toInt(), 0xFF1E1033.toInt(), 0xFF0A0812.toInt(), 0xFF141022.toInt(), 0xFF1E1833.toInt()),
        AccentTokens("Изумруд", 0xFFA7E8B0.toInt(), 0xFFC7E8B6.toInt(), 0xFF15331C.toInt(), 0xFF0A140D.toInt(), 0xFF16241B.toInt(), 0xFF1C2D22.toInt()),
        AccentTokens("Сирень", 0xFFD9C2F0.toInt(), 0xFFE3D2F3.toInt(), 0xFF2C1C40.toInt(), 0xFF110C18.toInt(), 0xFF1D1626.toInt(), 0xFF241C2F.toInt()),
        AccentTokens("Небо", 0xFFA9D7F0.toInt(), 0xFFCBE6F6.toInt(), 0xFF103142.toInt(), 0xFF09121A.toInt(), 0xFF13212B.toInt(), 0xFF182A35.toInt()),
        AccentTokens("Янтарь", 0xFFE8CE9A.toInt(), 0xFFEBD9AF.toInt(), 0xFF3A2C12.toInt(), 0xFF140F07.toInt(), 0xFF211A0F.toInt(), 0xFF2A2214.toInt()),
        AccentTokens("Графит", 0xFF8B8F96.toInt(), 0xFFC9CCD1.toInt(), 0xFF1C1E22.toInt(), 0xFF0A0A0B.toInt(), 0xFF151618.toInt(), 0xFF1D1E21.toInt())
    )

    // Exact hex tables from iOS CLDNewYearTheme.x lines 55-96
    val NEWYEAR_PALETTES = listOf(
        AccentTokens("Ёлка и золото", 0xFFFFD670.toInt(), 0xFFFCE39D.toInt(), 0xFF102419.toInt(), 0xFF06140E.toInt(), 0xFF0D2219.toInt(), 0xFF143326.toInt(), 0xFFF7FBF8.toInt(), 0xFF9AC2AE.toInt()),
        AccentTokens("Морозная сказка", 0xFF7DD3FC.toInt(), 0xFFBAE6FD.toInt(), 0xFF071C2E.toInt(), 0xFF060E1C.toInt(), 0xFF0D1B33.toInt(), 0xFF142747.toInt(), 0xFFF0F8FF.toInt(), 0xFF94B4D4.toInt()),
        AccentTokens("Рождественский бархат", 0xFFFCD34D.toInt(), 0xFFFDE68A.toInt(), 0xFF2B0C14.toInt(), 0xFF16070C.toInt(), 0xFF250D15.toInt(), 0xFF33141E.toInt(), 0xFFFFF5F0.toInt(), 0xFFCFA0AD.toInt())
    )

    val DESIGN_NAMES = arrayOf("MeowTok", "Liquid Glass", "Nothing UI", "🎄 Новый год")

    val style: Int get() = MeowPrefs.themeStyle.coerceIn(0, 3)
    val isNewYear: Boolean get() = style == DESIGN_NEW_YEAR
    val isGlass: Boolean get() = style == DESIGN_GLASS
    val isNothing: Boolean get() = style == DESIGN_NOTHING

    val tokens: AccentTokens
        get() = if (isNewYear) {
            NEWYEAR_PALETTES[MeowPrefs.newYearPalette.coerceIn(0, NEWYEAR_PALETTES.lastIndex)]
        } else {
            ACCENT_PRESETS[MeowPrefs.accentPreset.coerceIn(0, ACCENT_PRESETS.lastIndex)]
        }

    val accent: Int
        get() = if (isNothing) 0xFFF5F5F5.toInt() else tokens.accentBright

    val pillBg: Int
        get() = if (isNothing) 0xFFF5F5F5.toInt() else tokens.pillBg

    val pillFg: Int
        get() = if (isNothing) 0xFF0A0A0A.toInt() else tokens.pillFg

    val bg: Int
        get() = when (style) {
            DESIGN_NOTHING -> 0xFF000000.toInt()
            else -> tokens.bg0
        }

    val surfaceBg: Int get() = bg

    val cardBg: Int
        get() = when (style) {
            DESIGN_NOTHING -> 0xFF0F0F0F.toInt()
            DESIGN_GLASS -> 0x16FFFFFF
            else -> tokens.surface
        }

    val surface2: Int
        get() = when (style) {
            DESIGN_NOTHING -> 0xFF1C1C1C.toInt()
            DESIGN_GLASS -> 0x22FFFFFF
            else -> tokens.surface2
        }

    val borderStroke: Int
        get() = when (style) {
            DESIGN_NEW_YEAR -> withAlpha(tokens.accentBright, 0x42)
            DESIGN_GLASS -> 0x38FFFFFF
            DESIGN_NOTHING -> 0x2AFFFFFF
            else -> 0x16FFFFFF
        }

    val textPrimary: Int
        get() = when (style) {
            DESIGN_NOTHING -> 0xFFF5F5F5.toInt()
            DESIGN_GLASS -> Color.WHITE
            else -> tokens.textPrimary
        }

    val textMuted: Int
        get() = when (style) {
            DESIGN_NOTHING -> 0xFF8E8E8E.toInt()
            DESIGN_GLASS -> 0xA0FFFFFF.toInt()
            else -> tokens.textMuted
        }

    val cardRadiusDp: Int
        get() = when (style) {
            DESIGN_GLASS -> 28
            DESIGN_NOTHING -> 18
            else -> 24
        }

    val groupRadiusDp: Int
        get() = when (style) {
            DESIGN_GLASS -> 22
            DESIGN_NOTHING -> 12
            else -> 18
        }

    fun withAlpha(color: Int, alphaByte: Int): Int {
        return (color and 0x00FFFFFF) or ((alphaByte.coerceIn(0, 255)) shl 24)
    }

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()
    fun dpf(ctx: Context, v: Float): Float = v * ctx.resources.displayMetrics.density

    fun displayFont(ctx: Context, bold: Boolean = true): Typeface {
        return when (style) {
            DESIGN_NOTHING -> Typeface.create(Typeface.MONOSPACE, if (bold) Typeface.BOLD else Typeface.NORMAL)
            DESIGN_GLASS -> Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            else -> MeowAssets.loadNunito(ctx, bold)
        }
    }

    fun bodyFont(ctx: Context, bold: Boolean = false): Typeface {
        return when (style) {
            DESIGN_NOTHING -> Typeface.create(Typeface.MONOSPACE, if (bold) Typeface.BOLD else Typeface.NORMAL)
            DESIGN_GLASS -> Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            else -> MeowAssets.loadNunito(ctx, bold)
        }
    }

    fun roundedCard(
        ctx: Context,
        radiusDp: Int = cardRadiusDp,
        bg: Int = cardBg,
        stroke: Int = borderStroke
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(ctx, radiusDp).toFloat()
            setColor(bg)
            setStroke(dp(ctx, 1).coerceAtLeast(1), stroke)
        }
    }

    fun pill(ctx: Context, bg: Int = pillBg, radiusDp: Int = 18): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(ctx, radiusDp).toFloat()
            setColor(bg)
        }
    }
}
