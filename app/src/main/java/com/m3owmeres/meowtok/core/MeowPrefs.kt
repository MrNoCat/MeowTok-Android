package com.m3owmeres.meowtok.core

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

object MeowPrefs {
    private const val PREF_NAME = "meowtok_android_prefs"
    @Volatile
    private var prefs: SharedPreferences? = null

    fun init(ctx: Context) {
        if (prefs == null) {
            prefs = ctx.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun sp(): SharedPreferences? = prefs

    fun getBool(key: String, def: Boolean = false): Boolean = sp()?.getBoolean(key, def) ?: def
    fun setBool(key: String, value: Boolean) { sp()?.edit()?.putBoolean(key, value)?.apply() }

    fun getString(key: String, def: String = ""): String = sp()?.getString(key, def) ?: def
    fun setString(key: String, value: String) { sp()?.edit()?.putString(key, value)?.apply() }

    fun getInt(key: String, def: Int = 0): Int = sp()?.getInt(key, def) ?: def
    fun setInt(key: String, value: Int) { sp()?.edit()?.putInt(key, value)?.apply() }

    fun getFloat(key: String, def: Float = 1.0f): Float = sp()?.getFloat(key, def) ?: def
    fun setFloat(key: String, value: Float) { sp()?.edit()?.putFloat(key, value)?.apply() }

    fun getLong(key: String, def: Long = 0L): Long = sp()?.getLong(key, def) ?: def
    fun setLong(key: String, value: Long) { sp()?.edit()?.putLong(key, value)?.apply() }

    fun remove(key: String) { sp()?.edit()?.remove(key)?.apply() }

    fun resetAll() {
        sp()?.edit()?.clear()?.apply()
    }

    // --- Full iOS MeowTok Feature Parity Keys ---
    // 1. Feed & Video
    const val NO_ADS = "no_ads"
    const val NO_WATERMARK = "no_watermark"
    const val UNLOCK_DOWNLOAD = "unlock_download"
    const val AUTO_SCROLL = "auto_scroll"
    const val CLEAN_UI = "clean_ui"
    const val HIDE_TOP_TABS = "hide_top_tabs"
    const val SKIP_LIVE = "skip_live"
    const val EXACT_DATES = "exact_dates"
    const val FILL_SCREEN = "fill_screen"
    const val ANTI_HDR = "anti_hdr"
    const val ALWAYS_SEEKBAR = "always_seekbar"
    const val SEEK_WAVE = "seek_wave"
    const val VIDEO_META = "video_meta"
    const val ROUND_COVERS = "round_covers"
    const val BEAT_HAPTICS = "beat_haptics"
    const val AMBIENT_GLOW = "ambient_glow"
    const val PLAYBACK_SPEED = "playback_speed"
    const val REMEMBER_SPEED = "remember_speed"
    const val FAST_LAUNCH = "fast_launch"
    const val TRAFFIC_SAVER = "traffic_saver"

    // 2. Region & Privacy / Ghost
    const val REGION_ENABLED = "region_enabled"
    const val REGION_CODE = "region_code"
    const val GHOST_STORIES = "ghost_stories"
    const val GHOST_PROFILE = "ghost_profile"
    const val GHOST_TYPING = "ghost_typing"
    const val GHOST_READ = "ghost_read"
    const val GHOST_ONLINE = "ghost_online"
    const val BLOCK_TELEMETRY = "block_telemetry"
    const val EXTERNAL_BROWSER = "external_browser"

    // 3. SponsorBlock
    const val SPONSORBLOCK_ENABLED = "sponsorblock_enabled"
    const val SPONSORBLOCK_TOAST = "sponsorblock_toast"

    // 4. Music (Yandex Music & Spotify)
    const val YM_TOKEN = "ym_token"
    const val YM_UID = "ym_uid"
    const val YM_COOKIE = "ym_cookie"
    const val YM_PLAYLIST_KIND = "ym_playlist_kind"
    const val YM_PLAYLIST_TITLE = "ym_playlist_title"

    const val SP_TOKEN = "sp_token"
    const val SP_TOKEN_EXP = "sp_token_exp"
    const val SP_UID = "sp_uid"
    const val SP_PLAYLIST_ID = "sp_playlist_id"
    const val SP_PLAYLIST_TITLE = "sp_playlist_title"

    // 5. Appearance & New Year UI (exact iOS CLDDesign + CLDAccent + CLDNewYearPalette)
    const val THEME_STYLE = "theme_style" // 0=MeowTok (Material 3), 1=LiquidGlass, 2=NothingUI, 3=NewYear
    const val ACCENT_PRESET = "accent_preset" // 0=Cloud, 1=Green, 2=Purple, 3=Blue, 4=Amber, 5=Graphite
    const val ACCENT_COLOR = "accent_color"
    const val NEWYEAR_PALETTE = "newyear_palette" // 0=Pine & Gold, 1=Frost & Aurora, 2=Velvet Crimson
    const val NEWYEAR_SNOW = "newyear_snow"
    const val NEWYEAR_GARLAND = "newyear_garland"
    const val NEWYEAR_SNOWCAPS = "newyear_snowcaps"
    const val FLOATING_TABBAR = "floating_tabbar"
    const val GLOBAL_FONT = "global_font"
    const val LIKE_MORPH = "like_morph"
    const val TYPING_DUST = "typing_dust"
    const val OLED_BURNIN_GUARD = "oled_burnin_guard"
    const val HIGH_REFRESH_RATE = "high_refresh_rate"

    // 6. Comments, Inbox & Streaks
    const val COMMENT_COPY = "comment_copy"
    const val MESSAGE_EXACT_TIME = "message_exact_time"
    const val STREAK_GUARD = "streak_guard"

    // 7. Fun & Extras (Motion Cues, Pill Position)
    const val MOTION_CUES = "motion_cues"
    const val ZERO_G = "zero_g"
    const val PILL_X = "pill_x"
    const val PILL_Y = "pill_y"

    // 8. Auto-Update
    const val AUTO_UPDATE = "auto_update"
    const val LAST_UPDATE_CHECK = "last_update_check"
    const val SKIPPED_VERSION = "skipped_version"

    // Smart defaults matching iOS MeowTok
    val noAds: Boolean get() = getBool(NO_ADS, true)
    val noWatermark: Boolean get() = getBool(NO_WATERMARK, true)
    val unlockDownload: Boolean get() = getBool(UNLOCK_DOWNLOAD, true)
    val autoScroll: Boolean get() = getBool(AUTO_SCROLL, false)
    val cleanUI: Boolean get() = getBool(CLEAN_UI, false)
    val hideTopTabs: Boolean get() = getBool(HIDE_TOP_TABS, false)
    val skipLive: Boolean get() = getBool(SKIP_LIVE, false)
    val exactDates: Boolean get() = getBool(EXACT_DATES, true)
    val fillScreen: Boolean get() = getBool(FILL_SCREEN, false)
    val antiHdr: Boolean get() = getBool(ANTI_HDR, false)
    val alwaysSeekbar: Boolean get() = getBool(ALWAYS_SEEKBAR, true)
    val seekWave: Boolean get() = getBool(SEEK_WAVE, true)
    val videoMeta: Boolean get() = getBool(VIDEO_META, false)
    val roundCovers: Boolean get() = getBool(ROUND_COVERS, true)
    val beatHaptics: Boolean get() = getBool(BEAT_HAPTICS, false)
    val ambientGlow: Boolean get() = getBool(AMBIENT_GLOW, false)
    val playbackSpeed: Float get() = getFloat(PLAYBACK_SPEED, 1.0f)
    val rememberSpeed: Boolean get() = getBool(REMEMBER_SPEED, true)
    val fastLaunch: Boolean get() = getBool(FAST_LAUNCH, true)
    val trafficSaver: Boolean get() = getBool(TRAFFIC_SAVER, false)

    val regionEnabled: Boolean get() = getBool(REGION_ENABLED, false)
    val regionCode: String get() = getString(REGION_CODE, "US")
    val ghostStories: Boolean get() = getBool(GHOST_STORIES, false)
    val ghostProfile: Boolean get() = getBool(GHOST_PROFILE, false)
    val ghostTyping: Boolean get() = getBool(GHOST_TYPING, false)
    val ghostRead: Boolean get() = getBool(GHOST_READ, false)
    val ghostOnline: Boolean get() = getBool(GHOST_ONLINE, false)
    val blockTelemetry: Boolean get() = getBool(BLOCK_TELEMETRY, true)
    val externalBrowser: Boolean get() = getBool(EXTERNAL_BROWSER, false)

    val sponsorBlockEnabled: Boolean get() = getBool(SPONSORBLOCK_ENABLED, true)
    val sponsorBlockToast: Boolean get() = getBool(SPONSORBLOCK_TOAST, true)

    val themeStyle: Int get() = getInt(THEME_STYLE, 0)
    val accentPreset: Int get() = getInt(ACCENT_PRESET, 0)
    val accentColor: Int get() = getInt(ACCENT_COLOR, 0xFFA78BFA.toInt())
    val newYearPalette: Int get() = getInt(NEWYEAR_PALETTE, 0)
    val newYearSnow: Boolean get() = getBool(NEWYEAR_SNOW, true)
    val newYearGarland: Boolean get() = getBool(NEWYEAR_GARLAND, true)
    val newYearSnowcaps: Boolean get() = getBool(NEWYEAR_SNOWCAPS, true)
    val floatingTabBar: Boolean get() = getBool(FLOATING_TABBAR, true)
    val globalFont: Boolean get() = getBool(GLOBAL_FONT, true)
    val likeMorph: Boolean get() = getBool(LIKE_MORPH, true)
    val typingDust: Boolean get() = getBool(TYPING_DUST, false)
    val oledBurnInGuard: Boolean get() = getBool(OLED_BURNIN_GUARD, false)
    val highRefreshRate: Boolean get() = getBool(HIGH_REFRESH_RATE, true)

    val commentCopy: Boolean get() = getBool(COMMENT_COPY, true)
    val messageExactTime: Boolean get() = getBool(MESSAGE_EXACT_TIME, true)
    val streakGuard: Boolean get() = getBool(STREAK_GUARD, false)

    val motionCues: Boolean get() = getBool(MOTION_CUES, false)
    val zeroG: Boolean get() = getBool(ZERO_G, false)
    val autoUpdate: Boolean get() = getBool(AUTO_UPDATE, true)

    fun exportJson(): String {
        val all = sp()?.all ?: return "{}"
        val obj = JSONObject()
        for ((k, v) in all) {
            if (k.contains("token") || k.contains("cookie") || k.contains("crash")) continue
            obj.put(k, v)
        }
        return obj.toString(2)
    }

    fun importJson(raw: String): Boolean {
        return try {
            val obj = JSONObject(raw)
            val ed = sp()?.edit() ?: return false
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                when (val v = obj.get(k)) {
                    is Boolean -> ed.putBoolean(k, v)
                    is Int -> ed.putInt(k, v)
                    is Long -> ed.putLong(k, v)
                    is Double -> ed.putFloat(k, v.toFloat())
                    is String -> ed.putString(k, v)
                }
            }
            ed.apply()
            true
        } catch (t: Throwable) {
            MeowLogger.error("importJson failed", t)
            false
        }
    }
}
