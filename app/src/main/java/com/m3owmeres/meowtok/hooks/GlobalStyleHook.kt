package com.m3owmeres.meowtok.hooks

import android.graphics.Typeface
import android.widget.TextView
import com.m3owmeres.meowtok.core.MeowAssets
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowReflect
import com.m3owmeres.meowtok.theme.MeowTheme
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.callbacks.XC_LoadPackage

/**
 * 1-to-1 Android port of iOS CLDFontHook.x:
 * Applies MeowTok's signature rounded Nunito font globally across TikTok's own UI TextViews
 * (preserving bold/regular weight and skipping icon/emoji-only glyphs).
 */
object GlobalStyleHook {
    private val applying = ThreadLocal.withInitial { false }

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        MeowReflect.hookAllSafe(TextView::class.java, "setTypeface", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (applying.get() == true || !MeowPrefs.globalFont) return
                val tv = param.thisObject as? TextView ?: return
                val ctx = tv.context ?: return
                // Respect Nothing UI monospace mode or apply Nunito in MeowTok/NewYear/Glass
                if (MeowTheme.isNothing) return

                val style = if (param.args.size >= 2 && param.args[1] is Int) {
                    param.args[1] as Int
                } else {
                    (param.args.firstOrNull() as? Typeface)?.style ?: Typeface.NORMAL
                }
                val isBold = (style and Typeface.BOLD) != 0

                applying.set(true)
                try {
                    val nunito = MeowAssets.loadNunito(ctx, bold = isBold)
                    param.args[0] = nunito
                    if (param.args.size >= 2) param.args[1] = Typeface.NORMAL
                } catch (_: Throwable) {
                } finally {
                    applying.set(false)
                }
            }
        })

        MeowLogger.log("GlobalStyleHook installed")
    }
}
