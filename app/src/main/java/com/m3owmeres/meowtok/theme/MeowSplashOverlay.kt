package com.m3owmeres.meowtok.theme

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.m3owmeres.meowtok.core.MeowAssets
import com.m3owmeres.meowtok.core.MeowVersion

/**
 * Exact iOS MeowTok launch screen (matching photo #2 1-to-1):
 * - Warm gold-sand gradient (or New Year / Glass / Nothing background)
 * - Soft circular halo ring around the rounded-squircle sleeping cat icon
 * - Rounded Nunito bold white "🐾 MeowTok" title + "vX.Y.Z · @m3owmeres" subtitle
 * - Shown once on cold launch, fades out smoothly in ~0.85s
 */
object MeowSplashOverlay {
    @Volatile
    private var shownThisProcess = false

    fun showOnceIfNeeded(activity: Activity) {
        if (shownThisProcess) return
        shownThisProcess = true

        val decor = activity.window?.decorView as? ViewGroup ?: return
        val dp = { v: Int -> MeowTheme.dp(activity, v) }

        val colors = when (MeowTheme.style) {
            MeowTheme.DESIGN_NEW_YEAR -> intArrayOf(MeowTheme.tokens.surface2, MeowTheme.tokens.bg0)
            MeowTheme.DESIGN_NOTHING -> intArrayOf(0xFF0A0A0A.toInt(), 0xFF000000.toInt())
            MeowTheme.DESIGN_GLASS -> intArrayOf(0xFF231A3D.toInt(), 0xFF0C0916.toInt())
            else -> intArrayOf(0xFFC5B186.toInt(), 0xFF93825D.toInt())
        }

        val overlay = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors)
            isClickable = true
            elevation = dp(30).toFloat()
        }

        val haloSize = dp(138)
        val iconSize = dp(98)
        val halo = FrameLayout(activity).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0x28FFFFFF)
            }
            layoutParams = LinearLayout.LayoutParams(haloSize, haloSize)
        }

        val iconView = ImageView(activity).apply {
            val bmp = MeowAssets.roundedCatIcon(activity, iconSize, dp(24).toFloat())
            if (bmp != null) setImageBitmap(bmp)
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1).coerceAtLeast(1), 0x66FFFFFF)
            }
            layoutParams = FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
        }
        halo.addView(iconView)
        overlay.addView(halo)

        val title = TextView(activity).apply {
            text = "🐾 MeowTok"
            setTextColor(Color.WHITE)
            textSize = 27f
            typeface = MeowAssets.loadNunito(activity, bold = true)
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(4))
        }
        overlay.addView(title)

        val sub = TextView(activity).apply {
            text = "v${MeowVersion.VERSION} · ${MeowVersion.OWNER}"
            setTextColor(0xD8FFFFFF.toInt())
            textSize = 13.5f
            typeface = MeowAssets.loadNunito(activity, bold = false)
            gravity = Gravity.CENTER
        }
        overlay.addView(sub)

        decor.addView(
            overlay,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        overlay.postDelayed({
            overlay.animate()
                .alpha(0f)
                .setDuration(280L)
                .setListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        (overlay.parent as? ViewGroup)?.removeView(overlay)
                    }
                })
                .start()
        }, 780L)
    }
}
