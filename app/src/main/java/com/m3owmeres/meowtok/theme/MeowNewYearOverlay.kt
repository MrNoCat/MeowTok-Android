package com.m3owmeres.meowtok.theme

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.Choreographer
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.m3owmeres.meowtok.core.MeowPrefs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight, battery-friendly New Year festive overlay for Android TikTok:
 * - Soft glowing garland bulbs at the top edge
 * - Smoothly drifting snowflakes driven by Choreographer (auto-pauses when detached/hidden)
 */
class MeowNewYearOverlay(context: Context) : View(context), Choreographer.FrameCallback {

    private data class Flake(
        var x: Float,
        var y: Float,
        var r: Float,
        var speed: Float,
        var drift: Float,
        var phase: Float,
        var alpha: Int
    )

    private val flakes = ArrayList<Flake>(28)
    private val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
    private val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x88355C45.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val bulbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val bulbColors = intArrayOf(
        0xFFFF6B6B.toInt(),
        0xFFFFD166.toInt(),
        0xFF56E39F.toInt(),
        0xFF7AD7FF.toInt(),
        0xFFD896FF.toInt()
    )

    private var running = false
    private var lastFrameNs = 0L
    private var timeSec = 0f

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        if (flakes.isEmpty()) {
            val d = resources.displayMetrics.density
            repeat(28) {
                flakes.add(
                    Flake(
                        x = Random.nextFloat() * w,
                        y = Random.nextFloat() * h,
                        r = (1.6f + Random.nextFloat() * 3.0f) * d,
                        speed = (22f + Random.nextFloat() * 44f) * d,
                        drift = (8f + Random.nextFloat() * 18f) * d,
                        phase = Random.nextFloat() * 6.28f,
                        alpha = 110 + Random.nextInt(130)
                    )
                )
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startAnim()
    }

    override fun onDetachedFromWindow() {
        stopAnim()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) startAnim() else stopAnim()
    }

    private fun startAnim() {
        if (running) return
        running = true
        lastFrameNs = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun stopAnim() {
        if (!running) return
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        if (lastFrameNs != 0L) {
            val dt = ((frameTimeNanos - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            timeSec += dt
            val w = width.toFloat()
            val h = height.toFloat()
            if (w > 0 && h > 0 && MeowPrefs.newYearSnow) {
                for (f in flakes) {
                    f.y += f.speed * dt
                    f.x += sin(timeSec * 1.4f + f.phase) * f.drift * dt
                    if (f.y > h + f.r * 2f) {
                        f.y = -f.r * 2f
                        f.x = Random.nextFloat() * w
                    }
                    if (f.x < -f.r) f.x = w + f.r
                    if (f.x > w + f.r) f.x = -f.r
                }
            }
        }
        lastFrameNs = frameTimeNanos
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        if (w <= 0) return
        val d = resources.displayMetrics.density

        // Festive top garland
        if (MeowPrefs.newYearGarland) {
            val topY = statusBarHeight() + 6f * d
            val count = 11
            val step = w / count
            val wire = Path().apply {
                moveTo(0f, topY)
                for (i in 0 until count) {
                    val x1 = i * step + step * 0.5f
                    val x2 = (i + 1) * step
                    quadTo(x1, topY + 11f * d, x2, topY)
                }
            }
            canvas.drawPath(wire, wirePaint)

            for (i in 0 until count) {
                val cx = i * step + step * 0.5f
                val cy = topY + 8.5f * d
                val col = bulbColors[i % bulbColors.size]
                val pulse = 0.65f + 0.35f * sin(timeSec * 2.6f + i * 0.85f)
                glowPaint.color = (col and 0x00FFFFFF) or (((72 * pulse).toInt().coerceIn(20, 95)) shl 24)
                canvas.drawCircle(cx, cy, 10.5f * d, glowPaint)
                bulbPaint.color = (col and 0x00FFFFFF) or (((190 + 65 * pulse).toInt().coerceIn(170, 255)) shl 24)
                canvas.drawCircle(cx, cy, 4.0f * d, bulbPaint)
            }
        }

        // Frosted snowcap rim above the bottom tabbar (matching iOS New Year UI!)
        if (MeowPrefs.newYearSnowcaps && height > 200) {
            val barY = height - 60f * d
            val cap = Path().apply {
                moveTo(0f, barY)
                val bumps = 9
                val step = w / bumps
                for (i in 0 until bumps) {
                    val xMid = i * step + step * 0.5f
                    val xEnd = (i + 1) * step
                    quadTo(xMid, barY - 6.5f * d, xEnd, barY)
                }
                lineTo(w, barY + 4f * d)
                lineTo(0f, barY + 4f * d)
                close()
            }
            snowPaint.alpha = 195
            canvas.drawPath(cap, snowPaint)
        }

        // Falling snow
        if (MeowPrefs.newYearSnow) {
            for (f in flakes) {
                snowPaint.alpha = f.alpha
                canvas.drawCircle(f.x, f.y, f.r, snowPaint)
            }
        }
    }

    private fun statusBarHeight(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else (28 * resources.displayMetrics.density).toInt()
    }

    companion object {
        private const val OVERLAY_TAG = "meowtok_newyear_overlay"

        fun sync(activity: Activity) {
            val decor = activity.window?.decorView as? ViewGroup ?: return
            val existing = decor.findViewWithTag<View>(OVERLAY_TAG)
            if (MeowTheme.isNewYear && (MeowPrefs.newYearSnow || MeowPrefs.newYearGarland)) {
                if (existing == null) {
                    val v = MeowNewYearOverlay(activity).apply {
                        tag = OVERLAY_TAG
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                    decor.addView(v)
                }
            } else if (existing != null) {
                decor.removeView(existing)
            }
        }
    }
}
