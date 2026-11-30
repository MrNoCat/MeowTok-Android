package com.m3owmeres.meowtok.hooks

import com.m3owmeres.meowtok.core.MeowAssets
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowVersion
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.IXposedHookZygoteInit
import de.robv.android.xposed.callbacks.XC_LoadPackage

/**
 * Main Xposed / LSPosed / LSPatch entry point for MeowTok Android.
 * Each subsystem is isolated in its own try/catch so a TikTok update never crashes the app.
 */
class MeowTokEntry : IXposedHookZygoteInit, IXposedHookLoadPackage {
    companion object {
        private val TARGET_PACKAGES = setOf(
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.zhiliaoapp.musically.go",
            "com.ss.android.ugc.aweme"
        )
    }

    override fun initZygote(startupParam: IXposedHookZygoteInit.StartupParam) {
        MeowAssets.moduleApkPath = startupParam.modulePath
    }

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName !in TARGET_PACKAGES) return
        MeowLogger.log("MeowTok v${MeowVersion.VERSION} (${MeowVersion.OWNER}) loaded into ${lpparam.packageName}")

        runSafely("MeowCrashCatch") { com.m3owmeres.meowtok.core.MeowCrashCatch.install() }
        runSafely("ThemeAndUIHook") { ThemeAndUIHook.install(lpparam) }
        runSafely("AdBlockHook") { AdBlockHook.install(lpparam) }
        runSafely("RegionHook") { RegionHook.install(lpparam) }
        runSafely("GhostHook") { GhostHook.install(lpparam) }
        runSafely("DownloadHook") { DownloadHook.install(lpparam) }
        runSafely("FeedVideoHook") { FeedVideoHook.install(lpparam) }
        runSafely("SponsorBlockHook") { SponsorBlockHook.install(lpparam) }
        runSafely("FunAndVisualsHook") { FunAndVisualsHook.install(lpparam) }
        runSafely("InboxAndCommentsHook") { InboxAndCommentsHook.install(lpparam) }
        runSafely("GlobalStyleHook") { GlobalStyleHook.install(lpparam) }
    }

    private inline fun runSafely(name: String, block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            MeowLogger.error("$name init failed", t)
        }
    }
}
