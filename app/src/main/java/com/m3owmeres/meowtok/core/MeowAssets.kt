package com.m3owmeres.meowtok.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import java.io.File
import java.util.zip.ZipFile

/**
 * Loads bundled MeowTok visual assets (exact iOS sleeping-cat icon) from the embedded module APK
 * even when running inside TikTok's process via LSPatch.
 */
object MeowAssets {
    @Volatile
    var moduleApkPath: String? = null

    @Volatile
    private var cachedRawIcon: Bitmap? = null

    fun loadCatIcon(ctx: Context): Bitmap? {
        cachedRawIcon?.let { return it }

        // 1. Try direct ZipFile read from moduleApkPath (works inside LSPatch & LSPosed)
        val path = moduleApkPath ?: runCatching {
            MeowAssets::class.java.protectionDomain?.codeSource?.location?.path
        }.getOrNull()

        if (!path.isNullOrBlank() && File(path).exists()) {
            runCatching {
                ZipFile(path).use { zf ->
                    val entry = zf.getEntry("assets/meow_icon.png")
                    if (entry != null) {
                        zf.getInputStream(entry).use { inp ->
                            val bmp = BitmapFactory.decodeStream(inp)
                            if (bmp != null) {
                                cachedRawIcon = bmp
                                return bmp
                            }
                        }
                    }
                }
            }
        }

        // 2. Fallback: context assets (when running standalone LauncherActivity)
        runCatching {
            ctx.assets.open("meow_icon.png").use { inp ->
                val bmp = BitmapFactory.decodeStream(inp)
                if (bmp != null) {
                    cachedRawIcon = bmp
                    return bmp
                }
            }
        }

        return null
    }

    fun roundedCatIcon(ctx: Context, sizePx: Int, cornerRadiusPx: Float): Bitmap? {
        val raw = loadCatIcon(ctx) ?: return null
        val scaled = Bitmap.createScaledBitmap(raw, sizePx, sizePx, true)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(scaled, Rect(0, 0, sizePx, sizePx), rect, paint)
        return out
    }
}
