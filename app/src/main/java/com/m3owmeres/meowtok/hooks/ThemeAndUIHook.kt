package com.m3owmeres.meowtok.hooks

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowReflect
import com.m3owmeres.meowtok.core.MeowUpdater
import com.m3owmeres.meowtok.theme.MeowNewYearOverlay
import com.m3owmeres.meowtok.theme.MeowTheme
import com.m3owmeres.meowtok.ui.MeowSettingsDialog
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.lang.ref.WeakReference

/**
 * Coordinates Activity lifecycle hooks:
 * - Syncs New Year overlay (snowflakes + garland)
 * - Injects subtle MeowTok badge button in TikTok's top corner (opens MeowSettingsDialog)
 * - Triggers non-intrusive OTA auto-update check on launch
 */
object ThemeAndUIHook {
    private const val FAB_TAG = "meowtok_settings_pill"
    @Volatile
    private var topActivityRef: WeakReference<Activity>? = null

    fun currentActivity(): Activity? = topActivityRef?.get()?.takeUnless { it.isFinishing || it.isDestroyed }

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        MeowReflect.hookAllSafe(Activity::class.java, "onResume", object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val act = param.thisObject as? Activity ?: return
                MeowPrefs.init(act)
                topActivityRef = WeakReference(act)

                val clsName = act.javaClass.name
                // Apply New Year overlay across TikTok screens
                MeowNewYearOverlay.sync(act)

                // Inject sleek MeowTok settings pill on MainActivity & Settings screens
                if (clsName.contains("MainActivity", ignoreCase = true) ||
                    clsName.contains("Setting", ignoreCase = true)
                ) {
                    ensureMeowPill(act)
                    MeowUpdater.checkIfNeeded(act)
                }
            }
        })

        MeowLogger.log("ThemeAndUIHook installed")
    }

    private fun ensureMeowPill(activity: Activity) {
        val decor = activity.window?.decorView as? ViewGroup ?: return
        if (decor.findViewWithTag<View>(FAB_TAG) != null) return
        val dp = { v: Int -> MeowTheme.dp(activity, v) }
        val pill = TextView(activity).apply {
            tag = FAB_TAG
            text = "🐾"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = MeowTheme.roundedCard(activity, 18, 0xAA161524.toInt(), MeowTheme.borderStroke)
            setPadding(dp(9), dp(5), dp(9), dp(5))
            elevation = dp(8).toFloat()
            setOnClickListener { MeowSettingsDialog.show(activity) }
        }
        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.END
        ).apply {
            topMargin = dp(44)
            rightMargin = dp(12)
        }
        decor.addView(pill, lp)
    }
}
