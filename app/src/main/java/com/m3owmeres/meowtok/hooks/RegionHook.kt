package com.m3owmeres.meowtok.hooks

import android.telephony.TelephonyManager
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowReflect
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.util.Locale

object RegionHook {
    data class RegionInfo(val name: String, val iso: String, val mccmnc: String, val carrier: String, val lang: String)

    val REGIONS: LinkedHashMap<String, RegionInfo> = linkedMapOf(
        "US" to RegionInfo("США", "us", "310260", "T-Mobile", "en"),
        "GB" to RegionInfo("Великобритания", "gb", "23415", "Vodafone UK", "en"),
        "DE" to RegionInfo("Германия", "de", "26201", "Telekom.de", "de"),
        "KZ" to RegionInfo("Казахстан", "kz", "40101", "Beeline KZ", "ru"),
        "BY" to RegionInfo("Беларусь", "by", "25701", "A1 BY", "ru"),
        "UA" to RegionInfo("Украина", "ua", "25503", "Kyivstar", "uk"),
        "PL" to RegionInfo("Польша", "pl", "26001", "Plus", "pl"),
        "FR" to RegionInfo("Франция", "fr", "20801", "Orange F", "fr"),
        "NL" to RegionInfo("Нидерланды", "nl", "20408", "KPN", "nl"),
        "SE" to RegionInfo("Швеция", "se", "24001", "Telia", "sv"),
        "TR" to RegionInfo("Турция", "tr", "28601", "Turkcell", "tr"),
        "JP" to RegionInfo("Япония", "jp", "44010", "NTT DOCOMO", "ja"),
        "KR" to RegionInfo("Южная Корея", "kr", "45005", "SK Telecom", "ko"),
        "CA" to RegionInfo("Канада", "ca", "302720", "Rogers", "en"),
        "AU" to RegionInfo("Австралия", "au", "50501", "Telstra", "en"),
        "BR" to RegionInfo("Бразилия", "br", "72405", "Claro BR", "pt")
    )

    fun regionDisplayName(code: String): String = REGIONS[code]?.name ?: code

    private fun activeRegion(): RegionInfo? {
        if (!MeowPrefs.regionEnabled) return null
        return REGIONS[MeowPrefs.regionCode] ?: REGIONS["US"]
    }

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        val tm = TelephonyManager::class.java

        for (m in listOf("getSimCountryIso", "getNetworkCountryIso")) {
            MeowReflect.hookAllSafe(tm, m, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    activeRegion()?.let { param.result = it.iso }
                }
            })
        }

        for (m in listOf("getSimOperator", "getNetworkOperator")) {
            MeowReflect.hookAllSafe(tm, m, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    activeRegion()?.let { param.result = it.mccmnc }
                }
            })
        }

        for (m in listOf("getSimOperatorName", "getNetworkOperatorName")) {
            MeowReflect.hookAllSafe(tm, m, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    activeRegion()?.let { param.result = it.carrier }
                }
            })
        }

        MeowReflect.hookAllSafe(Locale::class.java, "getCountry", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                activeRegion()?.let { param.result = it.iso.uppercase(Locale.US) }
            }
        })

        // Hook TikTok's own region helper if present
        val regionCls = MeowReflect.findClassAny(
            lpparam.classLoader,
            "com.ss.android.ugc.aweme.language.RegionHelper",
            "com.ss.android.ugc.aweme.setting.services.SettingServiceImpl"
        )
        for (m in listOf("getRegion", "getStoreRegion", "getAppRegion")) {
            MeowReflect.hookAllSafe(regionCls, m, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    activeRegion()?.let { param.result = it.iso.uppercase(Locale.US) }
                }
            })
        }

        MeowLogger.log("RegionHook installed (active=${MeowPrefs.regionEnabled}, code=${MeowPrefs.regionCode})")
    }
}
