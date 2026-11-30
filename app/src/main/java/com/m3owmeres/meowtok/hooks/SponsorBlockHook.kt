package com.m3owmeres.meowtok.hooks

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowReflect
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.callbacks.XC_LoadPackage
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * SponsorBlock for TikTok (Android):
 * - Queries community SponsorBlock segments for TikTok video IDs (cached in-memory)
 * - Also detects obvious in-video promo/ad descriptions (promo code / link in bio / betting / casino)
 * - Auto-seeks past sponsored segments and shows a crisp skip toast
 */
object SponsorBlockHook {
    data class Segment(val startMs: Long, val endMs: Long, val category: String)

    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val cache = ConcurrentHashMap<String, List<Segment>>()
    private val inFlight = ConcurrentHashMap.newKeySet<String>()
    private var lastSkippedKey = ""

    private val PROMO_KEYWORDS = listOf(
        "промокод", "по промокоду", "ссылка в шапке", "ссылка в профиле",
        "1win", "1xbet", "melbet", "fonbet", "winline", "mostbet",
        "erid:", "реклама.", "ип ", "ооо ", "инн "
    )

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        val cl = lpparam.classLoader

        // Hook player progress callback to skip sponsored segments
        val playerCls = MeowReflect.findClassAny(
            cl,
            "com.ss.android.ugc.aweme.video.simplayer.SimPlayer",
            "com.ss.android.ugc.aweme.feed.controller.PlayerController"
        )
        MeowReflect.hookAllSafe(playerCls, "onPlayProgressChange", object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                if (!MeowPrefs.sponsorBlockEnabled) return
                val awemeId = param.args.firstOrNull { it is String } as? String ?: return
                val posMs = (param.args.firstOrNull { it is Long } as? Long) ?: return
                val durMs = (param.args.lastOrNull { it is Long } as? Long) ?: 0L

                val segs = cache[awemeId]
                if (segs == null) {
                    fetchSegmentsAsync(awemeId)
                    return
                }
                for (s in segs) {
                    if (posMs in s.startMs until (s.endMs - 300L)) {
                        val key = "$awemeId:${s.startMs}"
                        if (lastSkippedKey == key) return
                        lastSkippedKey = key
                        try {
                            val pct = if (durMs > 0) ((s.endMs.toFloat() / durMs.toFloat()) * 100f).coerceIn(0f, 99f) else 0f
                            de.robv.android.xposed.XposedHelpers.callMethod(param.thisObject, "seek", pct)
                        } catch (_: Throwable) {
                        }
                        if (MeowPrefs.sponsorBlockToast) {
                            ThemeAndUIHook.currentActivity()?.let { act ->
                                main.post { Toast.makeText(act, "MeowTok: пропуск рекламы (${s.category})", Toast.LENGTH_SHORT).show() }
                            }
                        }
                        break
                    }
                }
            }
        })

        MeowLogger.log("SponsorBlockHook installed")
    }

    fun isLikelySponsoredCaption(desc: String?): Boolean {
        if (desc.isNullOrBlank()) return false
        val lo = desc.lowercase()
        return PROMO_KEYWORDS.any { lo.contains(it) }
    }

    private fun fetchSegmentsAsync(videoId: String) {
        if (videoId.isBlank() || !inFlight.add(videoId)) return
        io.execute {
            try {
                val url = URL("https://sponsor.ajay.app/api/skipSegments?videoID=$videoId&categories=%5B%22sponsor%22%2C%22selfpromo%22%2C%22interaction%22%5D")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                if (conn.responseCode == 200) {
                    val arr = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
                    val out = ArrayList<Segment>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val seg = obj.optJSONArray("segment") ?: continue
                        if (seg.length() >= 2) {
                            out.add(
                                Segment(
                                    startMs = (seg.getDouble(0) * 1000.0).toLong(),
                                    endMs = (seg.getDouble(1) * 1000.0).toLong(),
                                    category = obj.optString("category", "sponsor")
                                )
                            )
                        }
                    }
                    cache[videoId] = out
                } else {
                    cache[videoId] = emptyList()
                }
            } catch (_: Throwable) {
                cache[videoId] = emptyList()
            } finally {
                inFlight.remove(videoId)
            }
        }
    }
}
