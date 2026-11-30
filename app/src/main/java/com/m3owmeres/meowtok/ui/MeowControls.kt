package com.m3owmeres.meowtok.ui

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.theme.MeowTheme

/**
 * 1-to-1 Android port of iOS MeowTok's CLDSealToggle (CLDRowView.m):
 * - MeowTok / New Year: slim 46x26dp capsule track + floating white pill knob
 * - Liquid Glass: 46x28dp frosted capsule + glowing glass pill knob
 * - Nothing UI: 42x24dp monochrome outline pill + sliding dot
 */
class MeowSwitchView(context: Context, initial: Boolean, private val onToggle: (Boolean) -> Unit) : View(context) {
    var isChecked: Boolean = initial
        private set

    private var animFrac: Float = if (initial) 1f else 0f
    private var animator: ValueAnimator? = null

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rect = RectF()

    init {
        isClickable = true
        setOnClickListener { toggle() }
    }

    fun toggle() {
        setChecked(!isChecked, animate = true)
        onToggle(isChecked)
    }

    fun setChecked(on: Boolean, animate: Boolean = true) {
        if (isChecked == on) return
        isChecked = on
        animator?.cancel()
        if (!animate) {
            animFrac = if (on) 1f else 0f
            invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(animFrac, if (on) 1f else 0f).apply {
            duration = 200L
            interpolator = DecelerateInterpolator(2f)
            addUpdateListener {
                animFrac = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeowTheme.dp(context, 48)
        val h = MeowTheme.dp(context, 30)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val d = resources.displayMetrics.density
        val design = MeowTheme.style

        val tw = (if (design == MeowTheme.DESIGN_NOTHING) 42f else 46f) * d
        val th = (when (design) {
            MeowTheme.DESIGN_GLASS -> 28f
            MeowTheme.DESIGN_NOTHING -> 24f
            else -> 26f
        }) * d
        val left = (width - tw) * 0.5f
        val top = (height - th) * 0.5f
        rect.set(left, top, left + tw, top + th)
        val r = th * 0.5f

        when (design) {
            MeowTheme.DESIGN_GLASS -> {
                val offColor = 0x29FFFFFF
                val onColor = MeowTheme.withAlpha(MeowTheme.accent, 0xF2)
                trackPaint.color = blend(offColor, onColor, animFrac)
                canvas.drawRoundRect(rect, r, r, trackPaint)
                strokePaint.color = 0x40FFFFFF
                strokePaint.strokeWidth = 1f * d
                canvas.drawRoundRect(rect, r, r, strokePaint)

                val kh = th - 4f * d
                val kw = kh + 4f * d
                val kx = left + 2f * d + (tw - 4f * d - kw) * animFrac
                val ky = top + 2f * d
                knobPaint.color = 0xF8FFFFFF.toInt()
                canvas.drawRoundRect(kx, ky, kx + kw, ky + kh, kh * 0.5f, kh * 0.5f, knobPaint)
            }
            MeowTheme.DESIGN_NOTHING -> {
                val ink = MeowTheme.textPrimary
                trackPaint.color = blend(0x00000000, ink, animFrac)
                canvas.drawRoundRect(rect, r, r, trackPaint)
                strokePaint.color = blend(MeowTheme.withAlpha(ink, 0x8C), ink, animFrac)
                strokePaint.strokeWidth = 1.4f * d
                canvas.drawRoundRect(rect, r, r, strokePaint)

                val dotR = (4.5f + 1.5f * animFrac) * d
                val minX = left + 10f * d
                val maxX = left + tw - 10f * d
                val cx = minX + (maxX - minX) * animFrac
                knobPaint.color = blend(MeowTheme.withAlpha(ink, 0xD9), MeowTheme.bg, animFrac)
                canvas.drawCircle(cx, top + th * 0.5f, dotR, knobPaint)
            }
            else -> {
                // MeowTok signature slim 46x26 pill switch
                val offBg = MeowTheme.surface2
                val onBg = MeowTheme.accent
                trackPaint.color = blend(offBg, onBg, animFrac)
                canvas.drawRoundRect(rect, r, r, trackPaint)
                if (animFrac < 0.9f) {
                    strokePaint.color = MeowTheme.borderStroke
                    strokePaint.strokeWidth = 1f * d
                    canvas.drawRoundRect(rect, r, r, strokePaint)
                }
                val ks = 20f * d
                val kx = left + 3f * d + (tw - 6f * d - ks) * animFrac
                val ky = top + 3f * d
                knobPaint.color = blend(0xD8FFFFFF.toInt(), MeowTheme.pillFg, if (MeowTheme.isNewYear) animFrac * 0.15f else 0f)
                if (!MeowTheme.isNewYear) knobPaint.color = Color.WHITE
                canvas.drawOval(kx, ky, kx + ks, ky + ks, knobPaint)
            }
        }
    }

    private fun blend(a: Int, b: Int, f: Float): Int {
        val af = f.coerceIn(0f, 1f)
        val aA = Color.alpha(a)
        val aR = Color.red(a)
        val aG = Color.green(a)
        val aB = Color.blue(a)
        val rA = (aA + (Color.alpha(b) - aA) * af).toInt()
        val rR = (aR + (Color.red(b) - aR) * af).toInt()
        val rG = (aG + (Color.green(b) - aG) * af).toInt()
        val rB = (aB + (Color.blue(b) - aB) * af).toInt()
        return Color.argb(rA, rR, rG, rB)
    }
}

/**
 * 1-to-1 Android port of iOS CLDSurfaceView + CLDNewYearApplySnowCap:
 * Draws rounded themed surface and sculpted icy snowcap along top edge in New Year theme.
 */
class MeowCardFrame(
    context: Context,
    private val radiusDp: Int = MeowTheme.cardRadiusDp,
    private val bgColor: Int = MeowTheme.cardBg
) : FrameLayout(context) {
    private val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xE6EEF8FF.toInt()
        style = Paint.Style.FILL
    }
    private val clipPath = Path()
    private val snowPath = Path()
    private val rect = RectF()

    init {
        background = MeowTheme.roundedCard(context, radiusDp, bgColor, MeowTheme.borderStroke)
        setWillNotDraw(false)
    }

    override fun dispatchDraw(canvas: Canvas) {
        val r = MeowTheme.dpf(context, radiusDp.toFloat())
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        clipPath.reset()
        clipPath.addRoundRect(rect, r, r, Path.Direction.CW)
        val save = canvas.save()
        canvas.clipPath(clipPath)
        super.dispatchDraw(canvas)

        if (MeowTheme.isNewYear && MeowPrefs.newYearSnowcaps && width > 40) {
            val d = resources.displayMetrics.density
            val w = width.toFloat()
            val depth = 7.5f * d
            snowPath.reset()
            snowPath.moveTo(0f, 0f)
            snowPath.lineTo(w, 0f)
            snowPath.lineTo(w, depth * 0.55f)
            val waves = 5
            val step = w / waves
            for (i in waves - 1 downTo 0) {
                val xMid = i * step + step * 0.5f
                val xLeft = i * step
                val dip = if (i % 2 == 0) depth else depth * 0.68f
                snowPath.quadTo(xMid, dip, xLeft, depth * 0.50f)
            }
            snowPath.close()
            canvas.drawPath(snowPath, snowPaint)
        }
        canvas.restoreToCount(save)
    }
}

/** Soft squircle icon badge (1-to-1 port of iOS CLDSparkChip). */
fun makeSparkChip(ctx: Context, glyph: String, sizeDp: Int = 40): FrameLayout {
    val sz = MeowTheme.dp(ctx, sizeDp)
    val chip = FrameLayout(ctx).apply {
        layoutParams = LinearLayout.LayoutParams(sz, sz)
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = MeowTheme.dpf(ctx, sizeDp * 0.34f)
            setColor(MeowTheme.withAlpha(MeowTheme.accent, 0x29))
            setStroke(MeowTheme.dp(ctx, 1).coerceAtLeast(1), MeowTheme.withAlpha(MeowTheme.accent, 0x45))
        }
    }
    chip.addView(TextView(ctx).apply {
        text = glyph
        textSize = sizeDp * 0.44f
        gravity = Gravity.CENTER
        layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
    })
    return chip
}

/** Tactile spring-scale press animation matching iOS CLDMenuTile. */
@SuppressLint("ClickableViewAccessibility")
fun View.attachMeowPressSpring(onClick: () -> Unit) {
    setOnTouchListener { v, ev ->
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(110L).start()
            }
            MotionEvent.ACTION_UP -> {
                v.animate().scaleX(1f).scaleY(1f).setDuration(220L).start()
                onClick()
            }
            MotionEvent.ACTION_CANCEL -> {
                v.animate().scaleX(1f).scaleY(1f).setDuration(220L).start()
            }
        }
        true
    }
}
