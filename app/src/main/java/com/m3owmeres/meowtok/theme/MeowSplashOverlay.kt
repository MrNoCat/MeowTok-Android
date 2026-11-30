package com.m3owmeres.meowtok.theme

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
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
 * Exact iOS MeowTok launch screen (matching photo #2):
 * - Warm gold-sand gradient (or New Year / OLED / Glass background matching active theme)
 * - Soft circular halo ring around the rounded-squircle sleeping cat icon
 * - Bold white "🐾 MeowTok" title + "vX.Y.Z · @m3owmeres" subtitle
 * - Shown once on cold launch, fades out seamlessly in ~0.85s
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
            MeowTheme.STYLE_NEW_YEAR -> intArrayOf(0xFF0E2A45.toInt(), 0xFF071524.toInt())
            MeowTheme.STYLE_OLED -> intArrayOf(0xFF09090C.toInt(), 0xFF000000.toInt())
            MeowTheme.STYLE_LIQUID_GLASS -> intArrayOf(0xFF21183A.toInt(), 0xFF100C1E.toInt())
            else -> intArrayOf(0xFFC5B186.toInt(), 0xFF93825D.toInt()) // Exact iOS warm-gold launch!
        }

        val overlay = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors)
            isClickable = true
            elevation = dp(30).toFloat()
        }

        // Halo ring around rounded-squircle sleeping cat icon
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
            typeface = Typeface.create("sans-serif-rounded", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(4))
        }
        overlay.addView(title)

        val sub = TextView(activity).apply {
            text = "v${MeowVersion.VERSION} · ${MeowVersion.OWNER}"
            setTextColor(0xD8FFFFFF.toInt())
            textSize = 13.5f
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
