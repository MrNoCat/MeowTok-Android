package com.m3owmeres.meowtok.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.m3owmeres.meowtok.theme.MeowTheme

/**
 * Floating bottom progress HUD card (Android counterpart of iOS CLDDownloadHUD).
 */
class MeowHUD private constructor(private val activity: Activity) {
    private val main = Handler(Looper.getMainLooper())
    private var root: LinearLayout? = null
    private var titleView: TextView? = null
    private var subView: TextView? = null
    private var progressBar: ProgressBar? = null

    private fun attach(title: String, subtitle: String) {
        main.post {
            val decor = activity.window?.decorView as? ViewGroup ?: return@post
            val dp = { v: Int -> MeowTheme.dp(activity, v) }

            val card = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                background = MeowTheme.roundedCard(activity, 18, MeowTheme.surfaceBg, MeowTheme.borderStroke)
                setPadding(dp(16), dp(12), dp(16), dp(12))
                elevation = dp(10).toFloat()
            }
            val tvTitle = TextView(activity).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 14.5f
                typeface = Typeface.DEFAULT_BOLD
            }
            val tvSub = TextView(activity).apply {
                text = subtitle
                setTextColor(MeowTheme.textMuted)
                textSize = 12.5f
                setPadding(0, dp(2), 0, dp(6))
            }
            val bar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = 12
                isIndeterminate = false
            }

            card.addView(tvTitle)
            card.addView(tvSub)
            card.addView(bar)

            val lp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            ).apply {
                leftMargin = dp(18)
                rightMargin = dp(18)
                bottomMargin = dp(82)
            }
            decor.addView(card, lp)

            root = card
            titleView = tvTitle
            subView = tvSub
            progressBar = bar
        }
    }

    fun updateProgress(pct: Int, subtitle: String? = null) {
        main.post {
            progressBar?.progress = pct.coerceIn(0, 100)
            if (subtitle != null) subView?.text = subtitle
        }
    }

    fun finish(title: String, subtitle: String = "") {
        main.post {
            titleView?.text = "✓ $title"
            subView?.text = subtitle
            progressBar?.progress = 100
            main.postDelayed({ dismiss() }, 1700L)
        }
    }

    fun fail(title: String) {
        main.post {
            titleView?.text = "⚠ $title"
            subView?.text = ""
            main.postDelayed({ dismiss() }, 2000L)
        }
    }

    fun dismiss() {
        main.post {
            val v = root ?: return@post
            (v.parent as? ViewGroup)?.removeView(v)
            root = null
        }
    }

    companion object {
        fun show(activity: Activity, title: String, subtitle: String): MeowHUD {
            return MeowHUD(activity).also { it.attach(title, subtitle) }
        }
    }
}
