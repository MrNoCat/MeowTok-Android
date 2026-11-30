package com.m3owmeres.meowtok.hooks

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.m3owmeres.meowtok.core.MeowAssets
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowReflect
import com.m3owmeres.meowtok.core.MeowUpdater
import com.m3owmeres.meowtok.theme.MeowNewYearOverlay
import com.m3owmeres.meowtok.theme.MeowSplashOverlay
import com.m3owmeres.meowtok.theme.MeowTheme
import com.m3owmeres.meowtok.ui.MeowSettingsDialog
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.lang.ref.WeakReference
import kotlin.math.abs

/**
 * Coordinates Activity lifecycle hooks:
 * - Shows exact iOS-style MeowTok cold-launch splash once
 * - Syncs New Year overlay (snowflakes + glowing garland + snowcaps)
 * - Applies 120Hz ProMotion, Anti-HDR, OLED Burn-In Guard & Vehicle Motion Cues
 * - Injects draggable MeowTok cat badge pill (tap = full-screen Settings, long-press = Quick Actions)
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
                val lo = clsName.lowercase()
                val isExcluded = lo.contains("splash") || lo.contains("login") || lo.contains("webview") || lo.contains("permission")

                act.window?.decorView?.post {
                    try {
                        if (!isExcluded && (lo.contains("main") || lo.contains("feed") || lo.contains("host"))) {
                            MeowSplashOverlay.showOnceIfNeeded(act)
                        }
                        FunAndVisualsHook.applyToActivity(act)
                        MeowNewYearOverlay.sync(act)
                        MusicBarHook.attachIfMusicScreen(act)
                        if (!isExcluded && (lo.contains("main") || lo.contains("feed") || lo.contains("host"))) {
                            FloatingTabBarHook.sync(act)
                            // Re-sync after TikTok finishes async tab layout inflation
                            act.window?.decorView?.postDelayed({ runCatching { FloatingTabBarHook.sync(act) } }, 650L)
                        }
                        if (!isExcluded && (lo.contains("main") || lo.contains("feed") || lo.contains("setting") || lo.contains("profile") || lo.contains("host"))) {
                            ensureMeowPill(act)
                        }
                    } catch (t: Throwable) {
                        MeowLogger.error("ThemeAndUIHook ui attach failed", t)
                    }
                }

                if (!isExcluded && (lo.contains("main") || lo.contains("feed") || lo.contains("host"))) {
                    MeowUpdater.checkIfNeeded(act)
                }
            }
        })

        MeowLogger.log("ThemeAndUIHook installed")
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensureMeowPill(activity: Activity) {
        val decor = activity.window?.decorView as? ViewGroup ?: return
        if (decor.findViewWithTag<View>(FAB_TAG) != null) return
        val dp = { v: Int -> MeowTheme.dp(activity, v) }

        val pill = LinearLayout(activity).apply {
            tag = FAB_TAG
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = MeowTheme.roundedCard(activity, 20, 0xCC151322.toInt(), MeowTheme.borderStroke)
            setPadding(dp(6), dp(5), dp(9), dp(5))
            elevation = dp(10).toFloat()
        }

        val iconSz = dp(24)
        val bmp = MeowAssets.roundedCatIcon(activity, iconSz, dp(8).toFloat())
        if (bmp != null) {
            pill.addView(ImageView(activity).apply {
                setImageBitmap(bmp)
                layoutParams = LinearLayout.LayoutParams(iconSz, iconSz).apply { rightMargin = dp(5) }
            })
        }
        pill.addView(TextView(activity).apply {
            text = "🐾"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })

        val dm = activity.resources.displayMetrics
        val savedX = MeowPrefs.getInt(MeowPrefs.PILL_X, dm.widthPixels - dp(72))
        val savedY = MeowPrefs.getInt(MeowPrefs.PILL_Y, dp(48))

        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.START
        ).apply {
            leftMargin = savedX.coerceIn(dp(8), (dm.widthPixels - dp(68)).coerceAtLeast(dp(8)))
            topMargin = savedY.coerceIn(dp(36), (dm.heightPixels - dp(120)).coerceAtLeast(dp(40)))
        }

        var downRawX = 0f
        var downRawY = 0f
        var startLeft = 0
        var startTop = 0
        var dragging = false
        var longTriggered = false
        val longRun = Runnable {
            if (!dragging) {
                longTriggered = true
                showQuickMenu(activity)
            }
        }

        pill.setOnTouchListener { v, ev ->
            val p = v.layoutParams as FrameLayout.LayoutParams
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = ev.rawX
                    downRawY = ev.rawY
                    startLeft = p.leftMargin
                    startTop = p.topMargin
                    dragging = false
                    longTriggered = false
                    v.postDelayed(longRun, 480L)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.rawX - downRawX
                    val dy = ev.rawY - downRawY
                    if (!dragging && (abs(dx) > dp(8) || abs(dy) > dp(8))) {
                        dragging = true
                        v.removeCallbacks(longRun)
                    }
                    if (dragging) {
                        p.leftMargin = (startLeft + dx.toInt()).coerceIn(dp(6), (dm.widthPixels - v.width - dp(6)).coerceAtLeast(dp(6)))
                        p.topMargin = (startTop + dy.toInt()).coerceIn(dp(32), (dm.heightPixels - v.height - dp(70)).coerceAtLeast(dp(36)))
                        v.layoutParams = p
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.removeCallbacks(longRun)
                    if (dragging) {
                        // Snap to nearest horizontal screen edge and persist
                        val snapRight = p.leftMargin + v.width / 2 > dm.widthPixels / 2
                        p.leftMargin = if (snapRight) (dm.widthPixels - v.width - dp(10)).coerceAtLeast(dp(8)) else dp(10)
                        v.layoutParams = p
                        MeowPrefs.setInt(MeowPrefs.PILL_X, p.leftMargin)
                        MeowPrefs.setInt(MeowPrefs.PILL_Y, p.topMargin)
                    } else if (!longTriggered && ev.actionMasked == MotionEvent.ACTION_UP) {
                        MeowSettingsDialog.show(activity)
                    }
                    true
                }
                else -> false
            }
        }

        decor.addView(pill, lp)
    }

    private fun showQuickMenu(activity: Activity) {
        val cleanState = if (MeowPrefs.cleanUI) "Выключить чистый экран" else "Включить чистый экран"
        AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("🐾 MeowTok — Быстрые действия")
            .setItems(
                arrayOf(
                    "Открыть настройки MeowTok",
                    cleanState,
                    "Яндекс Музыка (плейлист)",
                    "Spotify (плейлист)",
                    "Проверить обновления"
                )
            ) { _, idx ->
                when (idx) {
                    0 -> MeowSettingsDialog.show(activity)
                    1 -> {
                        MeowPrefs.setBool(MeowPrefs.CLEAN_UI, !MeowPrefs.cleanUI)
                        Toast.makeText(activity, if (MeowPrefs.cleanUI) "Чистый экран включён" else "Чистый экран выключен", Toast.LENGTH_SHORT).show()
                    }
                    2 -> MusicSaveHook.openYandexSetup(activity)
                    3 -> MusicSaveHook.openSpotifySetup(activity)
                    4 -> MeowUpdater.checkNow(activity, silentIfUpToDate = false)
                }
            }.show()
    }
}
