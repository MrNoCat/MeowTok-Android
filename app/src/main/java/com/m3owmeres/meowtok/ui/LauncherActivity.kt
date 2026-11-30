package com.m3owmeres.meowtok.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowUpdater
import com.m3owmeres.meowtok.core.MeowVersion
import com.m3owmeres.meowtok.theme.MeowTheme

/**
 * Companion launcher screen when MeowTokModule.apk is installed directly in LSPosed/LSPatch.
 * When embedded inside patched MeowTok.apk, MeowTok opens directly inside TikTok.
 */
class LauncherActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MeowPrefs.init(this)

        val dp = { v: Int -> MeowTheme.dp(this, v) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(0xFF0E0D16.toInt())
            setPadding(dp(24), dp(32), dp(24), dp(32))
        }

        root.addView(TextView(this).apply {
            text = "🐾 MeowTok Android"
            setTextColor(Color.WHITE)
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "v${MeowVersion.VERSION} · ${MeowVersion.OWNER}\n\n" +
                "Установите пропатченный MeowTok.apk или активируйте модуль в LSPosed / LSPatch для TikTok.\n\n" +
                "Настройки MeowTok открываются прямо внутри TikTok (долгое нажатие на вкладку «Профиль» или в настройках)."
            setTextColor(0xBBFFFFFF.toInt())
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, dp(24))
        })

        val settingsBtn = Button(this).apply {
            text = "Открыть настройки MeowTok"
            setTextColor(Color.WHITE)
            background = MeowTheme.pill(this@LauncherActivity, MeowTheme.accent, 20)
            setPadding(dp(22), dp(12), dp(22), dp(12))
            setOnClickListener { MeowSettingsDialog.show(this@LauncherActivity) }
        }
        root.addView(settingsBtn)

        val updateBtn = Button(this).apply {
            text = "Проверить обновления"
            setTextColor(Color.WHITE)
            background = MeowTheme.pill(this@LauncherActivity, 0xFF232136.toInt(), 20)
            setPadding(dp(22), dp(12), dp(22), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
            setOnClickListener { MeowUpdater.checkNow(this@LauncherActivity, silentIfUpToDate = false) }
        }
        root.addView(updateBtn)

        setContentView(root)
    }
}
