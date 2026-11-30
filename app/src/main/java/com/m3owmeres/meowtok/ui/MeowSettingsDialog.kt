package com.m3owmeres.meowtok.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.m3owmeres.meowtok.core.MeowAssets
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowUpdater
import com.m3owmeres.meowtok.core.MeowVersion
import com.m3owmeres.meowtok.hooks.MusicSaveHook
import com.m3owmeres.meowtok.hooks.RegionHook
import com.m3owmeres.meowtok.theme.MeowNewYearOverlay
import com.m3owmeres.meowtok.theme.MeowTheme

/**
 * Complete categorized MeowTok Settings UI rendered natively inside TikTok (zero XML resource conflicts).
 */
object MeowSettingsDialog {

    fun show(activity: Activity) {
        val dp = { v: Int -> MeowTheme.dp(activity, v) }
        val scroll = ScrollView(activity).apply {
            setBackgroundColor(MeowTheme.surfaceBg)
        }
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(22))
        }
        scroll.addView(root)

        // Header banner with exact iOS MeowTok cat icon
        val header = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = MeowTheme.roundedCard(activity, 20, MeowTheme.cardBg, MeowTheme.borderStroke)
            setPadding(dp(14), dp(14), dp(16), dp(14))
        }
        val iconPx = dp(52)
        val catBmp = MeowAssets.roundedCatIcon(activity, iconPx, dp(14).toFloat())
        if (catBmp != null) {
            header.addView(ImageView(activity).apply {
                setImageBitmap(catBmp)
                layoutParams = LinearLayout.LayoutParams(iconPx, iconPx).apply { rightMargin = dp(12) }
            })
        }
        val headerText = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        headerText.addView(TextView(activity).apply {
            text = "🐾 MeowTok ${MeowVersion.VERSION}"
            setTextColor(Color.WHITE)
            textSize = 19.5f
            typeface = Typeface.DEFAULT_BOLD
        })
        headerText.addView(TextView(activity).apply {
            text = "${MeowVersion.EDITION} · ${MeowVersion.OWNER}"
            setTextColor(MeowTheme.textMuted)
            textSize = 13f
            setPadding(0, dp(2), 0, 0)
        })
        header.addView(headerText)
        root.addView(header)

        // 1. Feed & Video
        addSection(activity, root, "Лента и видео")
        addToggle(activity, root, "Убрать рекламу", "Блокирует рекламные видео, баннеры и сплэш", MeowPrefs.NO_ADS, true)
        addToggle(activity, root, "Скачивание без водяного знака", "Сохраняет HD видео, фото и аудио в галерею", MeowPrefs.NO_WATERMARK, true)
        addToggle(activity, root, "Разблокировать скачивание", "Снимает запрет автора на сохранение роликов", MeowPrefs.UNLOCK_DOWNLOAD, true)
        addToggle(activity, root, "Автопрокрутка ленты", "Переключает видео автоматически после окончания", MeowPrefs.AUTO_SCROLL, false)
        addToggle(activity, root, "Чистый интерфейс", "Скрывает лишние подписи и элементы поверх видео", MeowPrefs.CLEAN_UI, false)
        addToggle(activity, root, "Пропускать прямые эфиры (LIVE)", "Скрывает стримы из рекомендаций", MeowPrefs.SKIP_LIVE, false)
        addToggle(activity, root, "Точные даты публикации", "Показывает дату и время вместо «2 дн. назад»", MeowPrefs.EXACT_DATES, true)
        addToggle(activity, root, "Заливка экрана (Fill)", "Заполняет экран без чёрных полос", MeowPrefs.FILL_SCREEN, false)
        addToggle(activity, root, "Анти-HDR", "Отключает ослепляющую яркость HDR-видео", MeowPrefs.ANTI_HDR, false)
        addToggle(activity, root, "Всегда показывать полосу перемотки", "Доступна даже на коротких видео", MeowPrefs.ALWAYS_SEEKBAR, true)
        addAction(activity, root, "Скорость воспроизведения: ${MeowPrefs.playbackSpeed}x", "Выбрать стандартную скорость (1.0x – 3.0x)") {
            val speeds = arrayOf("1.0x", "1.25x", "1.5x", "2.0x", "3.0x")
            val vals = floatArrayOf(1.0f, 1.25f, 1.5f, 2.0f, 3.0f)
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Скорость воспроизведения")
                .setItems(speeds) { _, idx ->
                    MeowPrefs.setFloat(MeowPrefs.PLAYBACK_SPEED, vals[idx])
                    Toast.makeText(activity, "Скорость: ${speeds[idx]}", Toast.LENGTH_SHORT).show()
                }.show()
        }

        // 2. Region & Privacy
        addSection(activity, root, "Регион и режим призрака")
        addToggle(activity, root, "Смена региона", "Подмена SIM/MCC/MNC и локали для ленты", MeowPrefs.REGION_ENABLED, false)
        addAction(activity, root, "Выбрать регион (${MeowPrefs.regionCode})", "Текущий регион: ${RegionHook.regionDisplayName(MeowPrefs.regionCode)}") {
            val codes = RegionHook.REGIONS.keys.toTypedArray()
            val labels = codes.map { "$it — ${RegionHook.regionDisplayName(it)}" }.toTypedArray()
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Регион TikTok")
                .setItems(labels) { _, idx ->
                    MeowPrefs.setString(MeowPrefs.REGION_CODE, codes[idx])
                    MeowPrefs.setBool(MeowPrefs.REGION_ENABLED, true)
                    Toast.makeText(activity, "Регион: ${labels[idx]} (перезапустите TikTok)", Toast.LENGTH_LONG).show()
                }.show()
        }
        addToggle(activity, root, "Призрак: скрыть просмотры историй", "Не отправлять отметку просмотра Story", MeowPrefs.GHOST_STORIES, false)
        addToggle(activity, root, "Призрак: скрыть визиты профиля", "Не отображаться в гостях профиля", MeowPrefs.GHOST_PROFILE, false)
        addToggle(activity, root, "Призрак: скрыть «печатает…»", "Не отправлять статус набора в чате", MeowPrefs.GHOST_TYPING, false)
        addToggle(activity, root, "Призрак: скрыть прочтение ЛС", "Сообщения остаются непрочитанными у собеседника", MeowPrefs.GHOST_READ, false)
        addToggle(activity, root, "Призрак: скрыть статус «в сети»", "Скрывает активность и время последнего визита", MeowPrefs.GHOST_ONLINE, false)
        addToggle(activity, root, "Блокировать телеметрию", "Отключает лишний трекинг и экономит трафик", MeowPrefs.BLOCK_TELEMETRY, true)

        // 3. Music & SponsorBlock
        addSection(activity, root, "Музыка и SponsorBlock")
        addToggle(activity, root, "SponsorBlock для TikTok", "Автопропуск рекламных интеграций внутри видео", MeowPrefs.SPONSORBLOCK_ENABLED, true)
        addToggle(activity, root, "Уведомление о пропуске рекламы", "Показывать короткий тост при пропуске сегмента", MeowPrefs.SPONSORBLOCK_TOAST, true)
        val ymCur = MeowPrefs.getString(MeowPrefs.YM_PLAYLIST_TITLE).ifEmpty { "не выбран" }
        addAction(activity, root, "Яндекс Музыка (плейлист: $ymCur)", "Войти в Яндекс ID и выбрать плейлист для треков") {
            MusicSaveHook.openYandexSetup(activity)
        }
        val spCur = MeowPrefs.getString(MeowPrefs.SP_PLAYLIST_TITLE).ifEmpty { "не выбран" }
        addAction(activity, root, "Spotify (плейлист: $spCur)", "Прямое добавление треков через Spotify Web API") {
            MusicSaveHook.openSpotifySetup(activity)
        }

        // 4. Appearance & New Year UI
        addSection(activity, root, "Оформление")
        val themeNames = arrayOf("Стандарт", "Liquid Glass", "OLED Чёрный", "🎄 Новый год")
        addAction(activity, root, "Тема оформления: ${themeNames.getOrElse(MeowPrefs.themeStyle) { "Стандарт" }}", "Сменить стиль интерфейса и новогоднее оформление") {
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Стиль оформления")
                .setItems(themeNames) { _, idx ->
                    MeowPrefs.setInt(MeowPrefs.THEME_STYLE, idx)
                    MeowNewYearOverlay.sync(activity)
                    Toast.makeText(activity, "Тема: ${themeNames[idx]}", Toast.LENGTH_SHORT).show()
                }.show()
        }
        addToggle(activity, root, "Новогодний снег", "Падающие снежинки поверх экрана в новогодней теме", MeowPrefs.NEWYEAR_SNOW, true) {
            MeowNewYearOverlay.sync(activity)
        }
        addToggle(activity, root, "Новогодняя гирлянда", "Светящаяся гирлянда в верхней части экрана", MeowPrefs.NEWYEAR_GARLAND, true) {
            MeowNewYearOverlay.sync(activity)
        }

        // 5. Speed, Traffic & Updates
        addSection(activity, root, "Оптимизация и автообновление")
        addToggle(activity, root, "Ускоренный запуск", "Пропускает лишние экраны запуска", MeowPrefs.FAST_LAUNCH, true)
        addToggle(activity, root, "Экономия интернет-трафика", "Ограничивает фоновую предзагрузку ленты без лагов", MeowPrefs.TRAFFIC_SAVER, false)
        addToggle(activity, root, "Автообновление MeowTok", "Автоматически проверять новые релизы на GitHub", MeowPrefs.AUTO_UPDATE, true)
        addAction(activity, root, "Проверить обновления сейчас", "Текущая версия: v${MeowVersion.VERSION} (build ${MeowVersion.BUILD})") {
            MeowUpdater.checkNow(activity, silentIfUpToDate = false)
        }
        addAction(activity, root, "Экспорт настроек (JSON)", "Скопировать настройки MeowTok в буфер обмена") {
            val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("MeowTok Settings", MeowPrefs.exportJson()))
            Toast.makeText(activity, "Настройки скопированы", Toast.LENGTH_SHORT).show()
        }
        addAction(activity, root, "Журнал отладки", "Посмотреть последние события MeowTok") {
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Журнал MeowTok")
                .setMessage(MeowLogger.dump().ifEmpty { "Журнал пуст" })
                .setPositiveButton("Закрыть", null)
                .setNeutralButton("Очистить") { _, _ -> MeowLogger.clear() }
                .show()
        }

        AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setView(scroll)
            .setPositiveButton("Готово", null)
            .show()
    }

    private fun addSection(ctx: Context, parent: LinearLayout, title: String) {
        val dp = { v: Int -> MeowTheme.dp(ctx, v) }
        parent.addView(TextView(ctx).apply {
            text = title.uppercase()
            setTextColor(MeowTheme.accent)
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), dp(16), dp(4), dp(6))
        })
    }

    private fun addToggle(
        ctx: Context,
        parent: LinearLayout,
        title: String,
        subtitle: String,
        key: String,
        def: Boolean,
        onChange: ((Boolean) -> Unit)? = null
    ) {
        val dp = { v: Int -> MeowTheme.dp(ctx, v) }
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = MeowTheme.roundedCard(ctx, 14)
            setPadding(dp(14), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        val texts = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(TextView(ctx).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 14.5f
            typeface = Typeface.DEFAULT_BOLD
        })
        texts.addView(TextView(ctx).apply {
            text = subtitle
            setTextColor(MeowTheme.textMuted)
            textSize = 12f
        })
        val sw = Switch(ctx).apply {
            isChecked = MeowPrefs.getBool(key, def)
            setOnCheckedChangeListener { _, checked ->
                MeowPrefs.setBool(key, checked)
                onChange?.invoke(checked)
            }
        }
        row.addView(texts)
        row.addView(sw)
        row.setOnClickListener { sw.toggle() }
        parent.addView(row)
    }

    private fun addAction(
        ctx: Context,
        parent: LinearLayout,
        title: String,
        subtitle: String,
        onClick: () -> Unit
    ) {
        val dp = { v: Int -> MeowTheme.dp(ctx, v) }
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = MeowTheme.roundedCard(ctx, 14)
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
            setOnClickListener { onClick() }
        }
        row.addView(TextView(ctx).apply {
            text = "$title ›"
            setTextColor(Color.WHITE)
            textSize = 14.5f
            typeface = Typeface.DEFAULT_BOLD
        })
        row.addView(TextView(ctx).apply {
            text = subtitle
            setTextColor(MeowTheme.textMuted)
            textSize = 12f
        })
        parent.addView(row)
    }
}
