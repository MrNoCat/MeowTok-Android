package com.m3owmeres.meowtok.core

import android.util.Log
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale

object MeowLogger {
    private const val TAG = "MeowTok"
    private const val MAX_LINES = 250
    private val ring = ArrayDeque<String>(MAX_LINES)
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    @Synchronized
    fun log(msg: String) {
        val line = "${fmt.format(Date())} $msg"
        if (ring.size >= MAX_LINES) ring.removeFirst()
        ring.addLast(line)
        try {
            Log.i(TAG, msg)
        } catch (_: Throwable) {
        }
    }

    @Synchronized
    fun error(msg: String, t: Throwable? = null) {
        val full = if (t != null) "$msg: ${t.javaClass.simpleName}: ${t.message}" else msg
        log("ERR $full")
    }

    @Synchronized
    fun dump(): String = ring.joinToString("\n")

    @Synchronized
    fun clear() = ring.clear()
}
