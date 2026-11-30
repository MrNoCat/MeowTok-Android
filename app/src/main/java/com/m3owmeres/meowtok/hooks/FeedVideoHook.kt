package com.m3owmeres.meowtok.hooks

import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowReflect
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FeedVideoHook {
    private val exactFmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        val cl = lpparam.classLoader

        // 1. Default playback speed
        val playerCls = MeowReflect.findClassAny(
            cl,
            "com.ss.android.ugc.aweme.video.simplayer.SimPlayer",
            "com.ss.android.ugc.playerkit.simapicommon.model.SimVideoUrlModel"
        )
        MeowReflect.hookAllSafe(playerCls, "setSpeed", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                val desired = MeowPrefs.playbackSpeed
                if (desired > 1.01f && param.args.isNotEmpty() && param.args[0] is Float) {
                    val cur = param.args[0] as Float
                    if (cur == 1.0f) param.args[0] = desired
                }
            }
        })

        // 2. Traffic saver: cap background video preload size without hurting active playback
        val preloadCls = MeowReflect.findClassAny(
            cl,
            "com.ss.android.ugc.aweme.video.preload.VideoPreloadManager",
            "com.ss.android.ugc.aweme.video.preload.DVideoPreloadManager"
        )
        MeowReflect.hookAllSafe(preloadCls, "preload", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (!MeowPrefs.trafficSaver) return
                // Cap preload chunk to 256 KB when traffic saver is enabled
                for (i in param.args.indices) {
                    val a = param.args[i]
                    if (a is Int && a > 256 * 1024) param.args[i] = 256 * 1024
                }
            }
        })

        // 3. Exact publish dates
        val timeFmtCls = MeowReflect.findClassAny(
            cl,
            "com.ss.android.ugc.aweme.utils.TimeUtils",
            "com.ss.android.ugc.aweme.utils.bd"
        )
        MeowReflect.hookAllSafe(timeFmtCls, "formatCreateTimeDesc", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (!MeowPrefs.exactDates) return
                val ts = param.args.firstOrNull { it is Long } as? Long ?: return
                val ms = if (ts < 10_000_000_000L) ts * 1000L else ts
                if (ms > 1_400_000_000_000L) {
                    param.result = exactFmt.format(Date(ms))
                }
            }
        })

        // 4. Auto-scroll on video completion
        val feedPanelCls = MeowReflect.findClassAny(
            cl,
            "com.ss.android.ugc.aweme.feed.panel.BaseListFragmentPanel",
            "com.ss.android.ugc.aweme.feed.panel.FullFeedFragmentPanel"
        )
        MeowReflect.hookAllSafe(feedPanelCls, "onPlayCompletedFirstTime", object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                if (!MeowPrefs.autoScroll) return
                val vp = MeowReflect.getFieldAny(param.thisObject, "mViewPager", "viewPager") ?: return
                val cur = MeowReflect.callAny(vp, "getCurrentItem") as? Int ?: return
                try {
                    de.robv.android.xposed.XposedHelpers.callMethod(vp, "setCurrentItem", cur + 1, true)
                } catch (_: Throwable) {
                }
            }
        })

        MeowLogger.log("FeedVideoHook installed")
    }
}
