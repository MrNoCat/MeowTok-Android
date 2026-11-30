package com.m3owmeres.meowtok.ui

import android.app.Activity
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
 * Floating bottom progress HUD card (1-to-1 Android counterpart of iOS CLDDownloadHUD,
 * complete with MeowTheme colors, Nunito font, and sculpted New Year snowcap!).
 */
class MeowHUD private constructor(private val activity: Activity) {
    private val main = Handler(Looper.getMainLooper())
    private var root: MeowCardFrame? = null
    private var titleView: TextView? = null
    private var subView: TextView? = null
    private var progressBar: ProgressBar? = null

    private fun attach(title: String, subtitle: String) {
        main.post {
            val decor = activity.window?.decorView as? ViewGroup ?: return@post
            val dp = { v: Int -> MeowTheme.dp(activity, v) }

            val frame = MeowCardFrame(activity, 20, MeowTheme.surface2).apply {
                elevation = dp(12).toFloat()
            }
            val inner = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(12))
            }
            val tvTitle = TextView(activity).apply {
                text = title
                setTextColor(MeowTheme.textPrimary)
                textSize = 15f
                typeface = MeowTheme.displayFont(activity, bold = true)
            }
            val tvSub = TextView(activity).apply {
                text = subtitle
                setTextColor(MeowTheme.textMuted)
                textSize = 12.5f
                typeface = MeowTheme.bodyFont(activity, bold = false)
                setPadding(0, dp(2), 0, dp(6))
            }
            val bar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = 14
                isIndeterminate = false
            }

            inner.addView(tvTitle)
            inner.addView(tvSub)
            inner.addView(bar)
            frame.addView(inner)

            val lp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            ).apply {
                leftMargin = dp(16)
                rightMargin = dp(16)
                bottomMargin = dp(82)
            }
            decor.addView(frame, lp)

            root = frame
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
