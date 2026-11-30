package com.m3owmeres.meowtok.hooks

import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowReflect
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.callbacks.XC_LoadPackage

object AdBlockHook {
    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        val cl = lpparam.classLoader

        // 1. Filter ad & LIVE items out of FeedItemList
        val feedListCls = MeowReflect.findClassAny(
            cl,
            "com.ss.android.ugc.aweme.feed.model.FeedItemList",
            "com.ss.android.ugc.aweme.feed.model.FeedResponse"
        )
        MeowReflect.hookAllSafe(feedListCls, "getItems", object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val list = param.result as? MutableList<*> ?: return
                if (!MeowPrefs.noAds && !MeowPrefs.skipLive) return
                val it = list.iterator()
                while (it.hasNext()) {
                    val aweme = it.next() ?: continue
                    if (MeowPrefs.noAds && isAdAweme(aweme)) {
                        it.remove()
                        continue
                    }
                    if (MeowPrefs.skipLive && isLiveAweme(aweme)) {
                        it.remove()
                    }
                }
            }
        })

        // 2. Neutralize Aweme.isAd / isSplashAd directly
        val awemeCls = MeowReflect.findClassAny(cl, "com.ss.android.ugc.aweme.feed.model.Aweme")
        for (m in listOf("isAd", "isSplashAd", "isAdTraffic", "isHotSearchAd")) {
            MeowReflect.hookAllSafe(awemeCls, m, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (MeowPrefs.noAds) param.result = false
                }
            })
        }

        // 3. Skip commercial splash ad overlays only (NEVER finish TikTok's launcher SplashActivity!)
        val splashAdCls = MeowReflect.findClassAny(
            cl,
            "com.bytedance.ies.ugc.aweme.commercialize.splash.show.NormalSplashAdActivity",
            "com.bytedance.ies.ugc.aweme.commercialize.splash.topview.TopViewSplashActivity"
        )
        MeowReflect.hookAllSafe(splashAdCls, "onCreate", object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                if (MeowPrefs.noAds || MeowPrefs.fastLaunch) {
                    (param.thisObject as? android.app.Activity)?.finish()
                }
            }
        })

        MeowLogger.log("AdBlockHook installed")
    }

    private fun isAdAweme(aweme: Any): Boolean {
        val rawAd = MeowReflect.getFieldAny(aweme, "awemeRawAd", "rawAd")
        if (rawAd != null) return true
        val isAd = MeowReflect.callAny(aweme, "isAd") as? Boolean
        return isAd == true
    }

    private fun isLiveAweme(aweme: Any): Boolean {
        val isLive = MeowReflect.callAny(aweme, "isLive") as? Boolean
        if (isLive == true) return true
        val awemeType = MeowReflect.getFieldAny(aweme, "awemeType") as? Int
        return awemeType == 101
    }
}
