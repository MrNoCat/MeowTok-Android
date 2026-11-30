package com.m3owmeres.meowtok.hooks

import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowReflect
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.net.HttpURLConnection
import java.net.URL

object GhostHook {
    private val TELEMETRY_HOSTS = listOf(
        "log-va.tiktokv.com",
        "log.tiktokv.com",
        "mon.tiktokv.com",
        "mcs-va.tiktokv.com",
        "analytics.tiktok.com",
        "applog"
    )

    private val GHOST_STORY_PATHS = listOf("/story/view", "/aweme/v1/story/view", "/tiktok/story/view")
    private val GHOST_PROFILE_PATHS = listOf("/profile/view", "/user/profile/visit", "/viewer/record")
    private val GHOST_TYPING_PATHS = listOf("/im/typing", "/typing_status", "/send_typing")
    private val GHOST_READ_PATHS = listOf("/im/mark_read", "/mark_conversation_read", "/read_receipt")
    private val GHOST_ONLINE_PATHS = listOf("/activity_status/report", "/im/heartbeat", "/online_status")

    fun shouldBlockUrl(url: String): Boolean {
        val lo = url.lowercase()
        if (MeowPrefs.blockTelemetry && TELEMETRY_HOSTS.any { lo.contains(it) }) return true
        if (MeowPrefs.ghostStories && GHOST_STORY_PATHS.any { lo.contains(it) }) return true
        if (MeowPrefs.ghostProfile && GHOST_PROFILE_PATHS.any { lo.contains(it) }) return true
        if (MeowPrefs.ghostTyping && GHOST_TYPING_PATHS.any { lo.contains(it) }) return true
        if (MeowPrefs.ghostRead && GHOST_READ_PATHS.any { lo.contains(it) }) return true
        if (MeowPrefs.ghostOnline && GHOST_ONLINE_PATHS.any { lo.contains(it) }) return true
        return false
    }

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        val cl = lpparam.classLoader

        // Hook OkHttp / TTNet request builders used across TikTok
        val okhttpReqBuilder = MeowReflect.findClassAny(cl, "okhttp3.Request\$Builder")
        MeowReflect.hookAllSafe(okhttpReqBuilder, "url", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                val arg = param.args.firstOrNull()?.toString() ?: return
                if (shouldBlockUrl(arg)) {
                    param.args[0] = if (param.args[0] is String) "https://127.0.0.1/" else param.args[0]
                }
            }
        })

        // Hook URL.openConnection for standard Java HTTP calls
        MeowReflect.hookAllSafe(URL::class.java, "openConnection", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                val u = (param.thisObject as? URL)?.toString() ?: return
                if (shouldBlockUrl(u)) {
                    param.throwable = java.io.IOException("Blocked by MeowTok Ghost/Privacy")
                }
            }
        })

        // Hook IM typing / read-receipt helper methods when present
        val imCls = MeowReflect.findClassAny(
            cl,
            "com.ss.android.ugc.aweme.im.sdk.chat.ui.base.BaseChatPanel",
            "com.ss.android.ugc.aweme.im.service.IIMService"
        )
        MeowReflect.hookAllSafe(imCls, "sendTypingStatus", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (MeowPrefs.ghostTyping) param.result = null
            }
        })
        MeowReflect.hookAllSafe(imCls, "markConversationRead", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (MeowPrefs.ghostRead) param.result = null
            }
        })

        MeowLogger.log("GhostHook installed")
    }
}
