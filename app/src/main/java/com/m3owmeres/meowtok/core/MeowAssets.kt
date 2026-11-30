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
import android.graphics.Typeface
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

/**
 * Loads bundled MeowTok visual assets (exact iOS sleeping-cat icon & Nunito rounded font)
 * from the embedded core APK even when running inside TikTok's process via LSPatch.
 */
object MeowAssets {
    @Volatile
    var moduleApkPath: String? = null

    @Volatile
    private var cachedRawIcon: Bitmap? = null

    @Volatile
    private var cachedNunitoRegular: Typeface? = null

    @Volatile
    private var cachedNunitoBold: Typeface? = null

    private fun resolveApkPath(): String? {
        return moduleApkPath ?: runCatching {
            MeowAssets::class.java.protectionDomain?.codeSource?.location?.path
        }.getOrNull()
    }

    fun loadCatIcon(ctx: Context): Bitmap? {
        cachedRawIcon?.let { return it }

        val path = resolveApkPath()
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

    fun loadNunito(ctx: Context, bold: Boolean = false): Typeface {
        val hit = if (bold) cachedNunitoBold else cachedNunitoRegular
        if (hit != null) return hit

        val fontFile = File(ctx.cacheDir, "cld_nunito.ttf")
        if (!fontFile.exists() || fontFile.length() < 10_000L) {
            var extracted = false
            val path = resolveApkPath()
            if (!path.isNullOrBlank() && File(path).exists()) {
                runCatching {
                    ZipFile(path).use { zf ->
                        val entry = zf.getEntry("assets/cld_nunito.ttf")
                        if (entry != null) {
                            zf.getInputStream(entry).use { inp ->
                                FileOutputStream(fontFile).use { out -> inp.copyTo(out) }
                            }
                            extracted = true
                        }
                    }
                }
            }
            if (!extracted) {
                runCatching {
                    ctx.assets.open("cld_nunito.ttf").use { inp ->
                        FileOutputStream(fontFile).use { out -> inp.copyTo(out) }
                    }
                }
            }
        }

        if (fontFile.exists() && fontFile.length() > 10_000L) {
            runCatching {
                val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Typeface.Builder(fontFile)
                        .setFontVariationSettings(if (bold) "'wght' 750" else "'wght' 520")
                        .build()
                } else {
                    Typeface.create(Typeface.createFromFile(fontFile), if (bold) Typeface.BOLD else Typeface.NORMAL)
                }
                if (bold) cachedNunitoBold = base else cachedNunitoRegular = base
                return base
            }
        }
        return Typeface.create("sans-serif-rounded", if (bold) Typeface.BOLD else Typeface.NORMAL)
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
