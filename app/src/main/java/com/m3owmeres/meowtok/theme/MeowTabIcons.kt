package com.m3owmeres.meowtok.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import java.util.concurrent.ConcurrentHashMap

/**
 * Crisp cached vector icons matching iOS MeowTok 1-to-1:
 * - Standard / Glass / Nothing tabbar icons (Home, Friends, Inbox, Profile)
 * - New Year multi-color festive icons (Snowy Chalet, Santa-Hat Friends, Gift Box, Santa Profile — matching screenshot #5!)
 * - Yandex Music & Spotify circular vector icons (matching screenshot #4!)
 */
object MeowTabIcons {
    private val cache = ConcurrentHashMap<String, Bitmap>()

    fun clearCache() = cache.clear()

    fun tabIcon(role: Int, selected: Boolean, sizePx: Int): Bitmap {
        val style = MeowTheme.style
        val pal = if (MeowTheme.isNewYear) MeowTheme.tokens.accentBright else MeowTheme.accent
        val key = "tab_${role}_${selected}_${style}_${pal}_${sizePx}"
        cache[key]?.let { return it }

        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = sizePx.toFloat()

        if (MeowTheme.isNewYear) {
            drawNewYearIcon(c, s, role, selected)
        } else {
            val fg = if (selected) MeowTheme.pillFg else MeowTheme.withAlpha(MeowTheme.textPrimary, 0xCC)
            drawCleanIcon(c, s, role, selected, fg)
        }
        cache[key] = bmp
        return bmp
    }

    private fun drawCleanIcon(c: Canvas, s: Float, role: Int, selected: Boolean, color: Int) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = if (selected) Paint.Style.FILL else Paint.Style.STROKE
            strokeWidth = s * 0.085f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        when (role) {
            0 -> { // Home house
                val p = Path().apply {
                    moveTo(s * 0.16f, s * 0.48f)
                    lineTo(s * 0.50f, s * 0.16f)
                    lineTo(s * 0.84f, s * 0.48f)
                    lineTo(s * 0.84f, s * 0.84f)
                    lineTo(s * 0.60f, s * 0.84f)
                    lineTo(s * 0.60f, s * 0.62f)
                    lineTo(s * 0.40f, s * 0.62f)
                    lineTo(s * 0.40f, s * 0.84f)
                    lineTo(s * 0.16f, s * 0.84f)
                    close()
                }
                c.drawPath(p, fill)
            }
            1 -> { // Friends (two people)
                c.drawCircle(s * 0.36f, s * 0.34f, s * 0.13f, fill)
                c.drawCircle(s * 0.68f, s * 0.38f, s * 0.11f, fill)
                c.drawArc(RectF(s * 0.12f, s * 0.52f, s * 0.60f, s * 0.94f), 180f, 180f, selected, fill)
                c.drawArc(RectF(s * 0.50f, s * 0.56f, s * 0.88f, s * 0.94f), 180f, 180f, selected, fill)
            }
            2 -> { // Inbox chat/envelope
                val r = RectF(s * 0.15f, s * 0.22f, s * 0.85f, s * 0.78f)
                c.drawRoundRect(r, s * 0.14f, s * 0.14f, fill)
                val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = if (selected) MeowTheme.pillBg else color
                    style = Paint.Style.STROKE
                    strokeWidth = s * 0.075f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                val flap = Path().apply {
                    moveTo(s * 0.22f, s * 0.34f)
                    lineTo(s * 0.50f, s * 0.56f)
                    lineTo(s * 0.78f, s * 0.34f)
                }
                c.drawPath(flap, line)
            }
            else -> { // Profile person
                c.drawCircle(s * 0.50f, s * 0.33f, s * 0.16f, fill)
                c.drawArc(RectF(s * 0.18f, s * 0.54f, s * 0.82f, s * 1.02f), 180f, 180f, selected, fill)
            }
        }
    }

    /** Multi-color festive vector icons matching iOS CLDNewYearTabIcon (screenshot #5). */
    private fun drawNewYearIcon(c: Canvas, s: Float, role: Int, selected: Boolean) {
        val bodyColor = if (selected) MeowTheme.pillFg else 0xE6E8F6FF.toInt()
        val snowWhite = 0xFFF8FCFF.toInt()
        val gold = MeowTheme.tokens.accentBright
        val red = 0xFFE63946.toInt()
        val iceCyan = 0xFF38BDF8.toInt()

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        when (role) {
            0 -> { // Cozy Snow-Roofed Chalet with glowing window & star (Главная)
                // House body
                p.color = bodyColor
                c.drawRoundRect(RectF(s * 0.22f, s * 0.44f, s * 0.78f, s * 0.86f), s * 0.08f, s * 0.08f, p)
                // Chimney + snow puff
                c.drawRoundRect(RectF(s * 0.64f, s * 0.20f, s * 0.76f, s * 0.42f), s * 0.03f, s * 0.03f, p)
                p.color = snowWhite
                c.drawRoundRect(RectF(s * 0.62f, s * 0.17f, s * 0.78f, s * 0.25f), s * 0.04f, s * 0.04f, p)
                // Snowy pitched roof
                val roof = Path().apply {
                    moveTo(s * 0.11f, s * 0.48f)
                    lineTo(s * 0.50f, s * 0.16f)
                    lineTo(s * 0.89f, s * 0.48f)
                    lineTo(s * 0.82f, s * 0.54f)
                    lineTo(s * 0.50f, s * 0.27f)
                    lineTo(s * 0.18f, s * 0.54f)
                    close()
                }
                c.drawPath(roof, p)
                // Door (cyan/teal)
                p.color = iceCyan
                c.drawRoundRect(RectF(s * 0.30f, s * 0.61f, s * 0.47f, s * 0.86f), s * 0.06f, s * 0.06f, p)
                // Glowing golden window
                p.color = gold
                c.drawRoundRect(RectF(s * 0.54f, s * 0.57f, s * 0.70f, s * 0.72f), s * 0.04f, s * 0.04f, p)
                // Little star at roof apex
                c.drawCircle(s * 0.50f, s * 0.12f, s * 0.055f, p)
            }
            1 -> { // Two friends wearing red Santa hats (Друзья)
                p.color = bodyColor
                c.drawCircle(s * 0.35f, s * 0.46f, s * 0.13f, p)
                c.drawCircle(s * 0.67f, s * 0.48f, s * 0.12f, p)
                c.drawArc(RectF(s * 0.13f, s * 0.62f, s * 0.57f, s * 0.96f), 180f, 180f, true, p)
                c.drawArc(RectF(s * 0.46f, s * 0.64f, s * 0.88f, s * 0.96f), 180f, 180f, true, p)

                // Red Santa hats
                p.color = red
                val h1 = Path().apply {
                    moveTo(s * 0.21f, s * 0.36f)
                    lineTo(s * 0.34f, s * 0.16f)
                    lineTo(s * 0.48f, s * 0.36f)
                    close()
                }
                val h2 = Path().apply {
                    moveTo(s * 0.54f, s * 0.38f)
                    lineTo(s * 0.68f, s * 0.19f)
                    lineTo(s * 0.80f, s * 0.38f)
                    close()
                }
                c.drawPath(h1, p)
                c.drawPath(h2, p)
                // White hat brims & pompoms
                p.color = snowWhite
                c.drawRoundRect(RectF(s * 0.20f, s * 0.33f, s * 0.49f, s * 0.39f), s * 0.03f, s * 0.03f, p)
                c.drawRoundRect(RectF(s * 0.53f, s * 0.35f, s * 0.81f, s * 0.41f), s * 0.03f, s * 0.03f, p)
                c.drawCircle(s * 0.34f, s * 0.15f, s * 0.045f, p)
                c.drawCircle(s * 0.68f, s * 0.18f, s * 0.045f, p)
            }
            2 -> { // Festive wrapped Gift Box with bow (Входящие)
                p.color = iceCyan
                c.drawRoundRect(RectF(s * 0.18f, s * 0.42f, s * 0.82f, s * 0.86f), s * 0.10f, s * 0.10f, p)
                c.drawRoundRect(RectF(s * 0.14f, s * 0.30f, s * 0.86f, s * 0.45f), s * 0.07f, s * 0.07f, p)
                // Ribbon cross
                p.color = snowWhite
                c.drawRect(RectF(s * 0.44f, s * 0.30f, s * 0.56f, s * 0.86f), p)
                c.drawRect(RectF(s * 0.18f, s * 0.58f, s * 0.82f, s * 0.68f), p)
                // Bow loops on top
                p.style = Paint.Style.STROKE
                p.strokeWidth = s * 0.07f
                c.drawOval(RectF(s * 0.28f, s * 0.14f, s * 0.50f, s * 0.31f), p)
                c.drawOval(RectF(s * 0.50f, s * 0.14f, s * 0.72f, s * 0.31f), p)
            }
            else -> { // Profile with festive Santa hat (Профиль)
                p.color = bodyColor
                c.drawCircle(s * 0.50f, s * 0.44f, s * 0.16f, p)
                c.drawArc(RectF(s * 0.20f, s * 0.63f, s * 0.80f, s * 1.02f), 180f, 180f, true, p)
                p.color = red
                val hat = Path().apply {
                    moveTo(s * 0.31f, s * 0.33f)
                    lineTo(s * 0.52f, s * 0.10f)
                    lineTo(s * 0.69f, s * 0.33f)
                    close()
                }
                c.drawPath(hat, p)
                p.color = snowWhite
                c.drawRoundRect(RectF(s * 0.30f, s * 0.29f, s * 0.70f, s * 0.36f), s * 0.04f, s * 0.04f, p)
                c.drawCircle(s * 0.52f, s * 0.10f, s * 0.055f, p)
            }
        }
    }

    /** Crisp circular yellow Yandex Music icon (matching iOS CLDYandexMusicIcon). */
    fun yandexIcon(sizePx: Int): Bitmap {
        val key = "ym_$sizePx"
        cache[key]?.let { return it }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = sizePx.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFFFFCC00.toInt() }
        c.drawCircle(s * 0.5f, s * 0.5f, s * 0.5f, p)
        p.color = 0xFF141414.toInt()
        c.drawOval(RectF(s * 0.28f, s * 0.55f, s * 0.54f, s * 0.76f), p)
        c.drawRoundRect(RectF(s * 0.47f, s * 0.23f, s * 0.56f, s * 0.65f), s * 0.04f, s * 0.04f, p)
        val flag = Path().apply {
            moveTo(s * 0.53f, s * 0.23f)
            quadTo(s * 0.75f, s * 0.28f, s * 0.74f, s * 0.46f)
            lineTo(s * 0.65f, s * 0.50f)
            quadTo(s * 0.66f, s * 0.38f, s * 0.53f, s * 0.34f)
            close()
        }
        c.drawPath(flag, p)
        cache[key] = bmp
        return bmp
    }

    /** Crisp circular green Spotify wave icon (matching iOS CLDSpotifyIcon). */
    fun spotifyIcon(sizePx: Int): Bitmap {
        val key = "sp_$sizePx"
        cache[key]?.let { return it }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = sizePx.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xFF1DB954.toInt() }
        c.drawCircle(s * 0.5f, s * 0.5f, s * 0.5f, p)
        p.style = Paint.Style.STROKE
        p.color = 0xFF101010.toInt()
        p.strokeCap = Paint.Cap.ROUND
        val waves = arrayOf(
            floatArrayOf(0.22f, 0.38f, 0.78f, 0.43f, 0.10f),
            floatArrayOf(0.27f, 0.54f, 0.73f, 0.58f, 0.085f),
            floatArrayOf(0.32f, 0.69f, 0.68f, 0.72f, 0.072f)
        )
        for (w in waves) {
            p.strokeWidth = s * w[4]
            val path = Path().apply {
                moveTo(s * w[0], s * w[1])
                quadTo(s * ((w[0] + w[2]) * 0.5f), s * (minOf(w[1], w[3]) - 0.11f), s * w[2], s * w[3])
            }
            c.drawPath(path, p)
        }
        cache[key] = bmp
        return bmp
    }
}
