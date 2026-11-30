package com.m3owmeres.meowtok.hooks

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.Toast
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.ui.MeowHUD
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Direct Music Saving for Android MeowTok:
 * - Yandex Music: built-in WebView Yandex ID OAuth + playlist picker/creator + POST /loader/upload-url MP3 UGC upload
 * - Spotify: built-in WebView login (native mobile UA on accounts.spotify.com, open.spotify.com-only token capture)
 *            + playlist / Liked Songs picker + direct Spotify Web API track search & add (zero file moving!)
 */
object MusicSaveHook {
    private val io = Executors.newCachedThreadPool()
    private val main = Handler(Looper.getMainLooper())
    private const val YM_OAUTH_URL = "https://oauth.yandex.ru/authorize?response_type=token&client_id=23cabbbdc6cd418abb4b39c32c41195d"
    private const val SP_LOGIN_URL = "https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F"
    private const val SP_LIKED_ID = "__liked__"

    // ======================== YANDEX MUSIC ========================

    fun openYandexSetup(activity: Activity) {
        val token = MeowPrefs.getString(MeowPrefs.YM_TOKEN)
        if (token.isEmpty()) {
            presentYandexLogin(activity) { ok -> if (ok) pickYandexPlaylist(activity) }
        } else {
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Яндекс Музыка")
                .setItems(arrayOf("Выбрать / создать плейлист", "Войти в другой аккаунт", "Выйти из Яндекса")) { _, idx ->
                    when (idx) {
                        0 -> pickYandexPlaylist(activity)
                        1 -> presentYandexLogin(activity) { ok -> if (ok) pickYandexPlaylist(activity) }
                        2 -> {
                            MeowPrefs.remove(MeowPrefs.YM_TOKEN)
                            MeowPrefs.remove(MeowPrefs.YM_UID)
                            MeowPrefs.remove(MeowPrefs.YM_PLAYLIST_KIND)
                            MeowPrefs.remove(MeowPrefs.YM_PLAYLIST_TITLE)
                            Toast.makeText(activity, "Вышли из Яндекс Музыки", Toast.LENGTH_SHORT).show()
                        }
                    }
                }.show()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun presentYandexLogin(activity: Activity, onDone: (Boolean) -> Unit) {
        var finished = false
        lateinit var dialog: AlertDialog
        val wv = WebView(activity).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            setBackgroundColor(0xFF12101A.toInt())
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val url = request.url.toString()
                    val tok = extractYandexToken(url)
                    if (tok != null && !finished) {
                        finished = true
                        MeowPrefs.setString(MeowPrefs.YM_TOKEN, tok)
                        val cookies = CookieManager.getInstance().getCookie("https://music.yandex.ru") ?: ""
                        if (cookies.isNotEmpty()) MeowPrefs.setString(MeowPrefs.YM_COOKIE, cookies)
                        dialog.dismiss()
                        onDone(true)
                        return true
                    }
                    return false
                }
            }
            loadUrl(YM_OAUTH_URL)
        }
        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(wv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (activity.resources.displayMetrics.heightPixels * 0.72f).toInt()))
        }
        dialog = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Вход в Яндекс Музыку")
            .setView(box)
            .setNegativeButton("Отмена") { _, _ -> if (!finished) { finished = true; onDone(false) } }
            .setOnCancelListener { if (!finished) { finished = true; onDone(false) } }
            .show()
    }

    private fun extractYandexToken(url: String): String? {
        val idx = url.indexOf("access_token=")
        if (idx < 0) return null
        val tail = url.substring(idx + 13)
        val end = tail.indexOfFirst { it == '&' || it == '#' }
        val tok = if (end >= 0) tail.substring(0, end) else tail
        return tok.takeIf { it.length >= 10 }
    }

    fun pickYandexPlaylist(activity: Activity, onPicked: (() -> Unit)? = null) {
        val token = MeowPrefs.getString(MeowPrefs.YM_TOKEN)
        if (token.isEmpty()) {
            presentYandexLogin(activity) { ok -> if (ok) pickYandexPlaylist(activity, onPicked) }
            return
        }
        val hud = MeowHUD.show(activity, "Яндекс Музыка", "Загружаю плейлисты…")
        io.execute {
            try {
                val stJson = httpGetJson("https://api.music.yandex.net/account/status", "OAuth $token")
                val uid = stJson?.optJSONObject("result")?.optJSONObject("account")?.opt("uid")?.toString().orEmpty()
                if (uid.isEmpty()) {
                    hud.fail("Нужен повторный вход в Яндекс")
                    return@execute
                }
                MeowPrefs.setString(MeowPrefs.YM_UID, uid)
                val plJson = httpGetJson("https://api.music.yandex.net/users/$uid/playlists/list", "OAuth $token")
                val arr = plJson?.optJSONArray("result") ?: JSONArray()
                val playlists = ArrayList<Pair<String, String>>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val kind = o.optInt("kind", -1)
                    val title = o.optString("title", "")
                    if (kind >= 1000 && title.isNotEmpty()) playlists.add(kind.toString() to title)
                }
                hud.dismiss()
                main.post {
                    val labels = (playlists.map { it.second } + "+ Создать плейлист «MeowTok»").toTypedArray()
                    AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                        .setTitle("Плейлист Яндекс Музыки")
                        .setItems(labels) { _, idx ->
                            if (idx < playlists.size) {
                                MeowPrefs.setString(MeowPrefs.YM_PLAYLIST_KIND, playlists[idx].first)
                                MeowPrefs.setString(MeowPrefs.YM_PLAYLIST_TITLE, playlists[idx].second)
                                Toast.makeText(activity, "Выбран: ${playlists[idx].second}", Toast.LENGTH_SHORT).show()
                                onPicked?.invoke()
                            } else {
                                createYandexPlaylist(activity, uid, token, onPicked)
                            }
                        }.show()
                }
            } catch (t: Throwable) {
                MeowLogger.error("pickYandexPlaylist failed", t)
                hud.fail("Ошибка загрузки плейлистов")
            }
        }
    }

    private fun createYandexPlaylist(activity: Activity, uid: String, token: String, onPicked: (() -> Unit)?) {
        val hud = MeowHUD.show(activity, "Яндекс Музыка", "Создаю плейлист «MeowTok»…")
        io.execute {
            try {
                val conn = (URL("https://api.music.yandex.net/users/$uid/playlists/create").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    setRequestProperty("Authorization", "OAuth $token")
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                }
                conn.outputStream.use { it.write("title=MeowTok&visibility=private".toByteArray()) }
                val res = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONObject("result")
                val kind = res?.opt("kind")?.toString().orEmpty()
                if (kind.isNotEmpty()) {
                    MeowPrefs.setString(MeowPrefs.YM_PLAYLIST_KIND, kind)
                    MeowPrefs.setString(MeowPrefs.YM_PLAYLIST_TITLE, "MeowTok")
                    hud.finish("Плейлист создан", "MeowTok")
                    main.post { onPicked?.invoke() }
                } else {
                    hud.fail("Не удалось создать плейлист")
                }
            } catch (t: Throwable) {
                MeowLogger.error("createYandexPlaylist failed", t)
                hud.fail("Ошибка создания плейлиста")
            }
        }
    }

    /** Uploads an MP3 file directly to the chosen Yandex Music playlist via POST /loader/upload-url. */
    fun uploadToYandexPlaylist(activity: Activity, audioFile: File) {
        val token = MeowPrefs.getString(MeowPrefs.YM_TOKEN)
        val uid = MeowPrefs.getString(MeowPrefs.YM_UID)
        val kind = MeowPrefs.getString(MeowPrefs.YM_PLAYLIST_KIND)
        val plTitle = MeowPrefs.getString(MeowPrefs.YM_PLAYLIST_TITLE, "MeowTok")
        if (token.isEmpty() || uid.isEmpty() || kind.isEmpty()) {
            pickYandexPlaylist(activity) { uploadToYandexPlaylist(activity, audioFile) }
            return
        }
        val hud = MeowHUD.show(activity, "Яндекс Музыка", "Загружаю в «$plTitle»…")
        io.execute {
            try {
                val encPath = URLEncoder.encode(audioFile.name, "UTF-8")
                val apiUrl = "https://api.music.yandex.net/loader/upload-url?uid=$uid&playlist-id=$uid:$kind&path=$encPath&visibility=private"
                val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Authorization", "OAuth $token")
                    setRequestProperty("Accept", "application/json")
                }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val postTarget = JSONObject(body).optString("post-target", "")
                if (postTarget.isEmpty()) {
                    hud.fail("Яндекс: HTTP $code")
                    return@execute
                }
                hud.updateProgress(60, "Отправляю аудио…")
                val targetUrl = if (postTarget.startsWith("//")) "https:$postTarget" else postTarget
                val boundary = "----MeowTokYM${UUID.randomUUID()}"
                val fileBytes = audioFile.readBytes()
                val mp = ByteArrayOutputStream().apply {
                    write("--$boundary\r\n".toByteArray())
                    write("Content-Disposition: form-data; name=\"file\"; filename=\"${audioFile.name}\"\r\n".toByteArray())
                    write("Content-Type: audio/mpeg\r\n\r\n".toByteArray())
                    write(fileBytes)
                    write("\r\n--$boundary--\r\n".toByteArray())
                }.toByteArray()
                val upConn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                    if (!targetUrl.contains("sign=")) setRequestProperty("Authorization", "OAuth $token")
                }
                upConn.outputStream.use { it.write(mp) }
                if (upConn.responseCode in 200..299) {
                    hud.finish("Добавлено в Яндекс Музыку", "Плейлист «$plTitle»")
                } else {
                    hud.fail("Яндекс: HTTP ${upConn.responseCode}")
                }
            } catch (t: Throwable) {
                MeowLogger.error("uploadToYandexPlaylist failed", t)
                hud.fail("Ошибка загрузки в Яндекс")
            }
        }
    }

    // ======================== SPOTIFY (DIRECT WEB API — NO FILE MOVING) ========================

    fun openSpotifySetup(activity: Activity) {
        val tok = MeowPrefs.getString(MeowPrefs.SP_TOKEN)
        if (tok.isEmpty()) {
            presentSpotifyLogin(activity) { token -> if (!token.isNullOrEmpty()) pickSpotifyPlaylist(activity) }
        } else {
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Spotify")
                .setItems(arrayOf("Выбрать / создать плейлист", "Войти в другой аккаунт", "Выйти из Spotify")) { _, idx ->
                    when (idx) {
                        0 -> pickSpotifyPlaylist(activity)
                        1 -> {
                            clearSpotify()
                            presentSpotifyLogin(activity) { token -> if (!token.isNullOrEmpty()) pickSpotifyPlaylist(activity) }
                        }
                        2 -> {
                            clearSpotify()
                            Toast.makeText(activity, "Вышли из Spotify", Toast.LENGTH_SHORT).show()
                        }
                    }
                }.show()
        }
    }

    private fun clearSpotify() {
        MeowPrefs.remove(MeowPrefs.SP_TOKEN)
        MeowPrefs.remove(MeowPrefs.SP_TOKEN_EXP)
        MeowPrefs.remove(MeowPrefs.SP_UID)
        MeowPrefs.remove(MeowPrefs.SP_PLAYLIST_ID)
        MeowPrefs.remove(MeowPrefs.SP_PLAYLIST_TITLE)
    }

    private class SpotifyBridge(private val onToken: (String, Long) -> Unit) {
        @JavascriptInterface
        fun postToken(token: String?, expMs: Long, isAnon: Boolean) {
            if (!isAnon && !token.isNullOrBlank() && token.length >= 40) {
                val cookies = CookieManager.getInstance().getCookie("https://open.spotify.com") ?: ""
                if (cookies.contains("sp_dc=")) {
                    onToken(token, expMs)
                }
            }
        }
    }

    private val SPOTIFY_OPEN_JS = """
        (function(){
          if(location.hostname!=='open.spotify.com')return;
          if(window.__cldSp)return;window.__cldSp=true;
          function send(t,e,a){try{if(t&&t.length>=40)window.MeowSp.postToken(t,e||0,!!a);}catch(_){}}
          var of=window.fetch;
          if(of){
            window.fetch=function(i,init){
              try{
                var h=(init&&init.headers)?init.headers:(i&&i.headers?i.headers:null);
                var auth=h?(typeof h.get==='function'?(h.get('authorization')||h.get('Authorization')):(h.authorization||h.Authorization)):null;
                if(auth&&auth.indexOf('Bearer ')===0)send(auth.slice(7).trim(),0,false);
              }catch(_){}
              var p=of.apply(this,arguments);
              try{
                var u=(typeof i==='string')?i:(i&&i.url?i.url:'');
                if(u&&(u.indexOf('/api/token')!==-1||u.indexOf('get_access_token')!==-1)){
                  p.then(function(r){r.clone().json().then(function(j){if(j&&j.accessToken)send(j.accessToken,j.accessTokenExpirationTimestampMs||0,j.isAnonymous===true);}).catch(function(){});}).catch(function(){});
                }
              }catch(_){}
              return p;
            };
          }
        })();
    """.trimIndent()

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    fun presentSpotifyLogin(activity: Activity, onDone: (String?) -> Unit) {
        var finished = false
        lateinit var dialog: AlertDialog
        val wv = WebView(activity).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            setBackgroundColor(0xFF0F1412.toInt())
            addJavascriptInterface(SpotifyBridge { tok, exp ->
                main.post {
                    if (finished) return@post
                    finished = true
                    val expSec = if (exp > 1_000_000_000_000L) exp / 1000L else (System.currentTimeMillis() / 1000L + 3000L)
                    MeowPrefs.setString(MeowPrefs.SP_TOKEN, tok)
                    MeowPrefs.setLong(MeowPrefs.SP_TOKEN_EXP, expSec)
                    dialog.dismiss()
                    onDone(tok)
                }
            }, "MeowSp")
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val scheme = request.url.scheme?.lowercase() ?: ""
                    if (scheme == "spotify" || scheme == "market") return true
                    return false
                }

                override fun onPageFinished(view: WebView, url: String) {
                    if (url.contains("open.spotify.com")) {
                        view.evaluateJavascript(SPOTIFY_OPEN_JS, null)
                    } else if (url.contains("accounts.spotify.com") && url.contains("/status")) {
                        view.loadUrl("https://open.spotify.com/")
                    }
                }
            }
            loadUrl(SP_LOGIN_URL)
        }
        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(wv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (activity.resources.displayMetrics.heightPixels * 0.72f).toInt()))
        }
        dialog = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Вход в Spotify")
            .setView(box)
            .setNegativeButton("Отмена") { _, _ -> if (!finished) { finished = true; onDone(null) } }
            .setOnCancelListener { if (!finished) { finished = true; onDone(null) } }
            .show()
    }

    fun pickSpotifyPlaylist(activity: Activity, onPicked: (() -> Unit)? = null) {
        val tok = MeowPrefs.getString(MeowPrefs.SP_TOKEN)
        if (tok.isEmpty()) {
            presentSpotifyLogin(activity) { t -> if (!t.isNullOrEmpty()) pickSpotifyPlaylist(activity, onPicked) }
            return
        }
        val hud = MeowHUD.show(activity, "Spotify", "Загружаю плейлисты…")
        io.execute {
            try {
                val me = httpGetJson("https://api.spotify.com/v1/me", "Bearer $tok")
                val uid = me?.optString("id", "").orEmpty()
                if (uid.isNotEmpty()) MeowPrefs.setString(MeowPrefs.SP_UID, uid)
                val pl = httpGetJson("https://api.spotify.com/v1/me/playlists?limit=25", "Bearer $tok")
                val arr = pl?.optJSONArray("items") ?: JSONArray()
                val list = ArrayList<Pair<String, String>>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.optString("id", "")
                    val name = o.optString("name", "")
                    if (id.isNotEmpty() && name.isNotEmpty()) list.add(id to name)
                }
                hud.dismiss()
                main.post {
                    val labels = (listOf("❤️ Любимые треки", "+ Создать плейлист «MeowTok»") + list.map { it.second }).toTypedArray()
                    AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                        .setTitle("Плейлист Spotify")
                        .setItems(labels) { _, idx ->
                            when (idx) {
                                0 -> {
                                    MeowPrefs.setString(MeowPrefs.SP_PLAYLIST_ID, SP_LIKED_ID)
                                    MeowPrefs.setString(MeowPrefs.SP_PLAYLIST_TITLE, "Любимые треки")
                                    onPicked?.invoke()
                                }
                                1 -> createSpotifyPlaylist(activity, tok, uid, onPicked)
                                else -> {
                                    val chosen = list[idx - 2]
                                    MeowPrefs.setString(MeowPrefs.SP_PLAYLIST_ID, chosen.first)
                                    MeowPrefs.setString(MeowPrefs.SP_PLAYLIST_TITLE, chosen.second)
                                    onPicked?.invoke()
                                }
                            }
                        }.show()
                }
            } catch (t: Throwable) {
                MeowLogger.error("pickSpotifyPlaylist failed", t)
                hud.fail("Ошибка загрузки плейлистов Spotify")
            }
        }
    }

    private fun createSpotifyPlaylist(activity: Activity, tok: String, uid: String, onPicked: (() -> Unit)?) {
        val hud = MeowHUD.show(activity, "Spotify", "Создаю плейлист «MeowTok»…")
        io.execute {
            try {
                val body = JSONObject().put("name", "MeowTok").put("public", false).toString()
                val res = httpJson("POST", "https://api.spotify.com/v1/me/playlists", "Bearer $tok", body)
                    ?: if (uid.isNotEmpty()) httpJson("POST", "https://api.spotify.com/v1/users/$uid/playlists", "Bearer $tok", body) else null
                val pid = res?.optString("id", "").orEmpty()
                if (pid.isNotEmpty()) {
                    MeowPrefs.setString(MeowPrefs.SP_PLAYLIST_ID, pid)
                    MeowPrefs.setString(MeowPrefs.SP_PLAYLIST_TITLE, "MeowTok")
                    hud.finish("Плейлист создан", "MeowTok")
                    main.post { onPicked?.invoke() }
                } else {
                    hud.fail("Не удалось создать плейлист")
                }
            } catch (t: Throwable) {
                MeowLogger.error("createSpotifyPlaylist failed", t)
                hud.fail("Ошибка Spotify")
            }
        }
    }

    /** Direct 1-tap Spotify track search & playlist/Liked Songs add (no file moving). */
    fun addTrackToSpotify(activity: Activity, query: String) {
        val tok = MeowPrefs.getString(MeowPrefs.SP_TOKEN)
        val plId = MeowPrefs.getString(MeowPrefs.SP_PLAYLIST_ID)
        val plTitle = MeowPrefs.getString(MeowPrefs.SP_PLAYLIST_TITLE, "Любимые треки")
        if (tok.isEmpty() || plId.isEmpty()) {
            pickSpotifyPlaylist(activity) { addTrackToSpotify(activity, query) }
            return
        }
        val hud = MeowHUD.show(activity, "Spotify", "Ищу «$query»…")
        io.execute {
            try {
                val enc = URLEncoder.encode(query, "UTF-8")
                val search = httpGetJson("https://api.spotify.com/v1/search?q=$enc&type=track&limit=3", "Bearer $tok")
                val items = search?.optJSONObject("tracks")?.optJSONArray("items")
                if (items == null || items.length() == 0) {
                    hud.fail("Трек не найден в Spotify")
                    return@execute
                }
                val first = items.getJSONObject(0)
                val trackId = first.optString("id", "")
                val name = first.optString("name", query)
                if (trackId.isEmpty()) {
                    hud.fail("Трек не найден")
                    return@execute
                }
                val ok = if (plId == SP_LIKED_ID) {
                    httpStatus("PUT", "https://api.spotify.com/v1/me/tracks", "Bearer $tok", JSONObject().put("ids", JSONArray().put(trackId)).toString()) in 200..299
                } else {
                    httpStatus("POST", "https://api.spotify.com/v1/playlists/$plId/tracks", "Bearer $tok", JSONObject().put("uris", JSONArray().put("spotify:track:$trackId")).toString()) in 200..299
                }
                if (ok) hud.finish("Добавлено в Spotify", "$name → «$plTitle»")
                else hud.fail("Не удалось добавить в Spotify")
            } catch (t: Throwable) {
                MeowLogger.error("addTrackToSpotify failed", t)
                hud.fail("Ошибка Spotify")
            }
        }
    }

    private fun httpGetJson(url: String, auth: String): JSONObject? = httpJson("GET", url, auth, null)

    private fun httpJson(method: String, url: String, auth: String, body: String?): JSONObject? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Authorization", auth)
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
        if (body != null) conn.outputStream.use { it.write(body.toByteArray()) }
        if (conn.responseCode !in 200..299) return null
        val txt = conn.inputStream.bufferedReader().use { it.readText() }
        return if (txt.isNotEmpty()) JSONObject(txt) else JSONObject()
    }

    private fun httpStatus(method: String, url: String, auth: String, body: String): Int {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Authorization", auth)
            setRequestProperty("Content-Type", "application/json")
            doOutput = true
        }
        conn.outputStream.use { it.write(body.toByteArray()) }
        return conn.responseCode
    }
}
