package com.m3owmeres.meowtok.hooks

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.TextView
import android.widget.Toast
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowReflect
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Comments, Inbox & Streaks helpers (Android counterpart of CLDCommentTools, CLDMessageTime, CLDStreak):
 * - Long-press copy on comment text views
 * - Exact HH:mm timestamps on DM messages
 */
object InboxAndCommentsHook {
    private val msgTimeFmt = SimpleDateFormat("HH:mm · dd.MM", Locale.getDefault())

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        val cl = lpparam.classLoader

        // 1. Copy comment text on long-press for TikTok comment TextViews
        val commentTvCls = MeowReflect.findClassAny(
            cl,
            "com.ss.android.ugc.aweme.views.MentionTextView",
            "com.bytedance.tux.input.TuxTextView"
        )
        MeowReflect.hookAllSafe(commentTvCls, "setText", object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                if (!MeowPrefs.commentCopy) return
                val tv = param.thisObject as? TextView ?: return
                if (tv.getTag(0x5E07C091) != null) return
                val cls = tv.parent?.javaClass?.name?.lowercase() ?: ""
                if (cls.contains("comment")) {
                    tv.setTag(0x5E07C091, true)
                    tv.setOnLongClickListener {
                        val txt = tv.text?.toString()?.trim().orEmpty()
                        if (txt.isNotEmpty()) {
                            val cm = tv.context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Comment", txt))
                            Toast.makeText(tv.context, "Комментарий скопирован", Toast.LENGTH_SHORT).show()
                            true
                        } else false
                    }
                }
            }
        })

        // 2. Exact DM message timestamps
        val imTimeCls = MeowReflect.findClassAny(
            cl,
            "com.ss.android.ugc.aweme.im.sdk.common.controller.utils.TimeUtils",
            "com.ss.android.ugc.aweme.im.common.util.TimeUtils"
        )
        MeowReflect.hookAllSafe(imTimeCls, "formatCreateTime", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (!MeowPrefs.messageExactTime) return
                val ts = param.args.firstOrNull { it is Long } as? Long ?: return
                val ms = if (ts < 10_000_000_000L) ts * 1000L else ts
                if (ms > 1_400_000_000_000L) {
                    param.result = msgTimeFmt.format(Date(ms))
                }
            }
        })

        MeowLogger.log("InboxAndCommentsHook installed")
    }
}
