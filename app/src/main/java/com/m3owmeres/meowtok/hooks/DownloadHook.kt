package com.m3owmeres.meowtok.hooks

import android.app.Activity
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowReflect
import com.m3owmeres.meowtok.ui.MeowHUD
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object DownloadHook {
    private val io = Executors.newCachedThreadPool()

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        val cl = lpparam.classLoader

        // 1. Unlock download flag on Aweme & AwemeControl
        val awemeCls = MeowReflect.findClassAny(cl, "com.ss.android.ugc.aweme.feed.model.Aweme")
        for (m in listOf("isPreventDownload", "isProhibited")) {
            MeowReflect.hookAllSafe(awemeCls, m, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (MeowPrefs.unlockDownload) param.result = false
                }
            })
        }

        val statusCls = MeowReflect.findClassAny(cl, "com.ss.android.ugc.aweme.feed.model.AwemeStatus")
        MeowReflect.hookAllSafe(statusCls, "isAllowDownload", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (MeowPrefs.unlockDownload) param.result = true
            }
        })

        // 2. Prefer watermark-free playAddr over downloadAddr when downloading
        val videoCls = MeowReflect.findClassAny(cl, "com.ss.android.ugc.aweme.feed.model.Video")
        MeowReflect.hookAllSafe(videoCls, "getDownloadAddr", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (!MeowPrefs.noWatermark) return
                val playAddr = MeowReflect.callAny(param.thisObject, "getPlayAddrH264", "getPlayAddr")
                if (playAddr != null) param.result = playAddr
            }
        })

        // Disable watermark suffix flag
        val aclCls = MeowReflect.findClassAny(cl, "com.ss.android.ugc.aweme.feed.model.ACLCommonShare")
        MeowReflect.hookAllSafe(aclCls, "getCode", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (MeowPrefs.unlockDownload) param.result = 0
            }
        })
        MeowReflect.hookAllSafe(aclCls, "getShowType", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (MeowPrefs.unlockDownload) param.result = 2
            }
        })

        MeowLogger.log("DownloadHook installed")
    }

    /**
     * Direct HD media downloader into Android Gallery (Movies/MeowTok or Pictures/MeowTok or Music/MeowTok)
     * with multi-URL fallback & Referer retry.
     */
    fun downloadToGallery(
        activity: Activity,
        urls: List<String>,
        fileName: String,
        mimeType: String,
        isImage: Boolean = false,
        isAudio: Boolean = false
    ) {
        if (urls.isEmpty()) return
        val hud = MeowHUD.show(activity, "MeowTok", "Скачиваю $fileName…")
        io.execute {
            var saved = false
            var lastErr = "Ошибка загрузки"
            for ((idx, rawUrl) in urls.withIndex()) {
                try {
                    val conn = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        instanceFollowRedirects = true
                        setRequestProperty(
                            "User-Agent",
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                        )
                        if (idx > 0) setRequestProperty("Referer", "https://www.tiktok.com/")
                    }
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        lastErr = "HTTP $code"
                        continue
                    }
                    val total = conn.contentLengthLong
                    val resolver = activity.contentResolver
                    val collection = when {
                        isImage -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                        isAudio -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                        else -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    }
                    val subDir = when {
                        isImage -> "${Environment.DIRECTORY_PICTURES}/MeowTok"
                        isAudio -> "${Environment.DIRECTORY_MUSIC}/MeowTok"
                        else -> "${Environment.DIRECTORY_MOVIES}/MeowTok"
                    }
                    val cv = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.MediaColumns.RELATIVE_PATH, subDir)
                            put(MediaStore.MediaColumns.IS_PENDING, 1)
                        }
                    }
                    val uri = resolver.insert(collection, cv) ?: continue
                    var readTotal = 0L
                    resolver.openOutputStream(uri)?.use { out ->
                        conn.inputStream.use { inp ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val n = inp.read(buf)
                                if (n <= 0) break
                                out.write(buf, 0, n)
                                readTotal += n
                                if (total > 0) {
                                    hud.updateProgress(((readTotal * 100) / total).toInt())
                                }
                            }
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                        resolver.update(uri, done, null, null)
                    }
                    if (readTotal > 0) {
                        saved = true
                        break
                    }
                } catch (t: Throwable) {
                    lastErr = t.message ?: "Ошибка сети"
                    MeowLogger.error("download mirror #$idx failed", t)
                }
            }
            if (saved) hud.finish("Сохранено", fileName) else hud.fail(lastErr)
        }
    }
}
