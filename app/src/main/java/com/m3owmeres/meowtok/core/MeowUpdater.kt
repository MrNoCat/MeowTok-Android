package com.m3owmeres.meowtok.core

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import com.m3owmeres.meowtok.ui.MeowHUD
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Built-in OTA Auto-Updater for patched MeowTok APK.
 * Checks GitHub Releases of MrNoCat/MeowTok-Android, downloads the newest MeowTok-*.apk,
 * and invokes Android's package installer in-place.
 */
object MeowUpdater {
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    @Volatile
    private var checkedThisLaunch = false

    fun checkIfNeeded(activity: Activity) {
        if (checkedThisLaunch || !MeowPrefs.autoUpdate) return
        val now = System.currentTimeMillis()
        val last = MeowPrefs.getLong(MeowPrefs.LAST_UPDATE_CHECK, 0L)
        if (now - last < 4L * 3600L * 1000L) return // check at most once every 4 hours automatically
        checkedThisLaunch = true
        checkNow(activity, silentIfUpToDate = true)
    }

    fun checkNow(activity: Activity, silentIfUpToDate: Boolean) {
        io.execute {
            try {
                MeowPrefs.setLong(MeowPrefs.LAST_UPDATE_CHECK, System.currentTimeMillis())
                val conn = (URL(MeowVersion.RELEASES_API).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "MeowTok-Android/${MeowVersion.VERSION}")
                }
                if (conn.responseCode !in 200..299) {
                    if (!silentIfUpToDate) {
                        main.post { Toast.makeText(activity, "MeowTok: не удалось проверить обновления (HTTP ${conn.responseCode})", Toast.LENGTH_SHORT).show() }
                    }
                    return@execute
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "").removePrefix("v").trim()
                val notes = json.optString("body", "").trim()
                val htmlUrl = json.optString("html_url", "")

                if (tag.isEmpty() || !isNewer(tag, MeowVersion.VERSION)) {
                    if (!silentIfUpToDate) {
                        main.post {
                            Toast.makeText(activity, "У вас последняя версия MeowTok v${MeowVersion.VERSION}", Toast.LENGTH_SHORT).show()
                        }
                    }
                    return@execute
                }

                if (silentIfUpToDate && MeowPrefs.getString(MeowPrefs.SKIPPED_VERSION) == tag) {
                    return@execute
                }

                // Prefer standalone patched MeowTok-*.apk; fallback to MeowTok-Module-*.apk
                var apkUrl = ""
                var apkName = "MeowTok-$tag.apk"
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    var fallbackUrl = ""
                    var fallbackName = ""
                    for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        val name = a.optString("name", "")
                        val dl = a.optString("browser_download_url", "")
                        if (!name.endsWith(".apk", ignoreCase = true) || dl.isEmpty()) continue
                        if (!name.contains("Module", ignoreCase = true)) {
                            apkUrl = dl
                            apkName = name
                            break
                        } else if (fallbackUrl.isEmpty()) {
                            fallbackUrl = dl
                            fallbackName = name
                        }
                    }
                    if (apkUrl.isEmpty() && fallbackUrl.isNotEmpty()) {
                        apkUrl = fallbackUrl
                        apkName = fallbackName
                    }
                }

                main.post {
                    if (activity.isFinishing || activity.isDestroyed) return@post
                    val msg = buildString {
                        append("Доступна новая версия MeowTok v$tag (текущая v${MeowVersion.VERSION}).")
                        if (notes.isNotEmpty()) {
                            append("\n\n")
                            append(notes.take(700))
                        }
                    }
                    AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                        .setTitle("Обновление MeowTok v$tag")
                        .setMessage(msg)
                        .setPositiveButton(if (apkUrl.isNotEmpty()) "Обновить сейчас" else "Открыть релиз") { _, _ ->
                            if (apkUrl.isNotEmpty()) {
                                downloadAndInstall(activity, apkUrl, apkName)
                            } else if (htmlUrl.isNotEmpty()) {
                                activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(htmlUrl)))
                            }
                        }
                        .setNeutralButton("Пропустить") { _, _ ->
                            MeowPrefs.setString(MeowPrefs.SKIPPED_VERSION, tag)
                        }
                        .setNegativeButton("Позже", null)
                        .show()
                }
            } catch (t: Throwable) {
                MeowLogger.error("AutoUpdate check failed", t)
                if (!silentIfUpToDate) {
                    main.post { Toast.makeText(activity, "Ошибка проверки обновлений", Toast.LENGTH_SHORT).show() }
                }
            }
        }
    }

    private fun downloadAndInstall(activity: Activity, apkUrl: String, fileName: String) {
        val hud = MeowHUD.show(activity, "Обновление MeowTok", "Скачиваю $fileName…")
        io.execute {
            try {
                val outDir = activity.externalCacheDir ?: activity.cacheDir
                val apkFile = File(outDir, fileName)
                val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "MeowTok-Android/${MeowVersion.VERSION}")
                }
                val total = conn.contentLengthLong
                var readTotal = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(apkFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            readTotal += n
                            if (total > 0) {
                                val pct = ((readTotal * 100) / total).toInt().coerceIn(0, 100)
                                hud.updateProgress(pct, "Скачано $pct%")
                            }
                        }
                    }
                }
                hud.finish("Скачано", "Открываю установщик…")
                main.post { launchApkInstaller(activity, apkFile) }
            } catch (t: Throwable) {
                MeowLogger.error("APK update download failed", t)
                hud.fail("Не удалось скачать обновление")
            }
        }
    }

    private fun launchApkInstaller(activity: Activity, apkFile: File) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.packageManager.canRequestPackageInstalls()) {
                Toast.makeText(activity, "Разрешите установку из неизвестных источников для автообновления", Toast.LENGTH_LONG).show()
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${activity.packageName}")
                )
                activity.startActivity(permIntent)
                return
            }

            // Use Android PackageInstaller session API (works cleanly inside any host app without needing FileProvider manifest edits!)
            val pi = activity.packageManager.packageInstaller
            val params = android.content.pm.PackageInstaller.SessionParams(
                android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL
            )
            val sessionId = pi.createSession(params)
            val session = pi.openSession(sessionId)
            apkFile.inputStream().use { input ->
                session.openWrite("meowtok_update", 0, apkFile.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val intent = Intent(activity, activity.javaClass).apply {
                action = "com.m3owmeres.meowtok.UPDATE_COMMIT"
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_MUTABLE
            } else {
                android.app.PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pending = android.app.PendingIntent.getActivity(activity, sessionId, intent, flags)
            session.commit(pending.intentSender)
            session.close()
        } catch (t: Throwable) {
            MeowLogger.error("launchApkInstaller failed", t)
            Toast.makeText(activity, "Файл сохранён: ${apkFile.absolutePath}", Toast.LENGTH_LONG).show()
        }
    }

    private fun isNewer(remote: String, current: String): Boolean {
        val r = remote.split(".").mapNotNull { it.toIntOrNull() }
        val c = current.split(".").mapNotNull { it.toIntOrNull() }
        val max = maxOf(r.size, c.size)
        for (i in 0 until max) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }
}
