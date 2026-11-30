package com.m3owmeres.meowtok.core

import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight crash catcher (Android counterpart of iOS CLDCrashCatch.m).
 * Records the last uncaught exception into MeowPrefs so it can be inspected in Settings.
 */
object MeowCrashCatch {
    private const val KEY_LAST_CRASH = "meowtok_last_crash"
    @Volatile
    private var installed = false

    fun install() {
        if (installed) return
        installed = true
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val report = "[$ts] Thread=${thread.name}\n${sw.toString().take(3500)}"
                MeowPrefs.setString(KEY_LAST_CRASH, report)
                MeowLogger.error("UNCAUGHT on ${thread.name}", throwable)
            } catch (_: Throwable) {
            }
            prev?.uncaughtException(thread, throwable)
        }
    }

    fun lastCrash(): String = MeowPrefs.getString(KEY_LAST_CRASH)
    fun clear() = MeowPrefs.remove(KEY_LAST_CRASH)
}
