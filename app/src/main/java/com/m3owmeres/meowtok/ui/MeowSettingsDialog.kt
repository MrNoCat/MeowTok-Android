package com.m3owmeres.meowtok.ui

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.m3owmeres.meowtok.core.MeowAssets
import com.m3owmeres.meowtok.core.MeowCrashCatch
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowUpdater
import com.m3owmeres.meowtok.core.MeowVersion
import com.m3owmeres.meowtok.hooks.FunAndVisualsHook
import com.m3owmeres.meowtok.hooks.MusicSaveHook
import com.m3owmeres.meowtok.hooks.RegionHook
import com.m3owmeres.meowtok.theme.MeowNewYearOverlay
import com.m3owmeres.meowtok.theme.MeowTheme

/**
 * Full-screen iOS-style MeowTok Settings modal sheet (matching iOS CLDSettingsViewController 1-to-1).
 */
object MeowSettingsDialog {

    fun show(activity: Activity) {
        val dp = { v: Int -> MeowTheme.dp(activity, v) }
        val dialog = Dialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(MeowTheme.surfaceBg)
        }

        // Top custom navigation bar (like iOS sheet header with balanced "Готово" pill)
        val topBar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(MeowTheme.cardBg)
            setPadding(dp(16), dp(14), dp(16), dp(12))
        }
        topBar.addView(TextView(activity).apply {
            text = "🐾 MeowTok"
            setTextColor(Color.WHITE)
            textSize = 18.5f
            typeface = Typeface.create("sans-serif-rounded", Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        topBar.addView(TextView(activity).apply {
            text = "Готово"
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            background = MeowTheme.pill(activity, MeowTheme.accent, 16)
            setPadding(dp(16), dp(7), dp(16), dp(7))
            setOnClickListener { dialog.dismiss() }
        })
        container.addView(topBar)

        val scroll = ScrollView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(34))
        }
        scroll.addView(root)
        container.addView(scroll)

        // Hero banner with exact iOS MeowTok sleeping cat icon
        val hero = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = MeowTheme.roundedCard(activity, 22, MeowTheme.cardBg, MeowTheme.borderStroke)
            setPadding(dp(14), dp(14), dp(16), dp(14))
        }
        val iconPx = dp(58)
        val catBmp = MeowAssets.roundedCatIcon(activity, iconPx, dp(16).toFloat())
        if (catBmp != null) {
            hero.addView(ImageView(activity).apply {
                setImageBitmap(catBmp)
                layoutParams = LinearLayout.LayoutParams(iconPx, iconPx).apply { rightMargin = dp(14) }
            })
        }
        val heroText = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        heroText.addView(TextView(activity).apply {
            text = "MeowTok ${MeowVersion.VERSION}"
            setTextColor(Color.WHITE)
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
        })
        heroText.addView(TextView(activity).apply {
            text = "${MeowVersion.EDITION} · ${MeowVersion.OWNER} · Build ${MeowVersion.BUILD}"
            setTextColor(MeowTheme.textMuted)
            textSize = 12.5f
            setPadding(0, dp(2), 0, 0)
        })
        hero.addView(heroText)
        root.addView(hero)

        // ==================== 1. Лента и видео ====================
        addSection(activity, root, "🎬 Лента и видео")
        addToggle(activity, root, "Убрать рекламу", "Блокирует рекламные видео, баннеры и сплэш-рекламу", MeowPrefs.NO_ADS, true)
        addToggle(activity, root, "Скачивание без водяного знака", "Сохраняет HD видео, фото и MP3 в галерею", MeowPrefs.NO_WATERMARK, true)
        addToggle(activity, root, "Разблокировать скачивание", "Снимает запрет автора на сохранение роликов", MeowPrefs.UNLOCK_DOWNLOAD, true)
        addToggle(activity, root, "Автопрокрутка ленты", "Переключает на следующее видео после завершения", MeowPrefs.AUTO_SCROLL, false)
        addToggle(activity, root, "Запомнить скорость", "Сохраняет выбранную скорость между роликами", MeowPrefs.REMEMBER_SPEED, true)
        addAction(activity, root, "Скорость по умолчанию: ${MeowPrefs.playbackSpeed}x", "Выбрать 1.0x / 1.25x / 1.5x / 2.0x / 3.0x") {
            val speeds = arrayOf("1.0x", "1.25x", "1.5x", "2.0x", "3.0x")
            val vals = floatArrayOf(1.0f, 1.25f, 1.5f, 2.0f, 3.0f)
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Скорость воспроизведения")
                .setItems(speeds) { _, idx ->
                    MeowPrefs.setFloat(MeowPrefs.PLAYBACK_SPEED, vals[idx])
                    Toast.makeText(activity, "Скорость: ${speeds[idx]}", Toast.LENGTH_SHORT).show()
                }.show()
        }
        addToggle(activity, root, "Пропускать прямые эфиры (LIVE)", "Убирает стримы из ленты рекомендаций", MeowPrefs.SKIP_LIVE, false)
        addToggle(activity, root, "Точные даты публикации", "Показывает дату и время (дд.мм.гггг ЧЧ:мм)", MeowPrefs.EXACT_DATES, true)
        addToggle(activity, root, "Заливка экрана (Fill)", "Заполняет экран без чёрных полос", MeowPrefs.FILL_SCREEN, false)
        addToggle(activity, root, "Анти-HDR", "Отключает ослепляющую яркость HDR-видео", MeowPrefs.ANTI_HDR, false) {
            FunAndVisualsHook.applyToActivity(activity)
        }
        addToggle(activity, root, "Всегда показывать перемотку", "Полоса прогресса даже на коротких видео", MeowPrefs.ALWAYS_SEEKBAR, true)
        addToggle(activity, root, "Чистый интерфейс", "Скрывает лишние кнопки и подписи поверх видео", MeowPrefs.CLEAN_UI, false)
        addToggle(activity, root, "Скрыть верхние вкладки", "Убирает верхнее меню «Рекомендации / Подписки»", MeowPrefs.HIDE_TOP_TABS, false)
        addToggle(activity, root, "Метаданные видео", "Разрешение, FPS, битрейт и кодек ролика", MeowPrefs.VIDEO_META, false)
        addToggle(activity, root, "Скруглённые обложки", "Мягкое скругление превью в профиле", MeowPrefs.ROUND_COVERS, true)
        addToggle(activity, root, "Подсветка Ambient", "Мягкое свечение вокруг видео", MeowPrefs.AMBIENT_GLOW, false)
        addToggle(activity, root, "Тактильный отклик в бит", "Лёгкая вибрация на акцентах музыки", MeowPrefs.BEAT_HAPTICS, false)

        // ==================== 2. Оформление ====================
        addSection(activity, root, "🎨 Оформление (1-в-1 с iOS)")
        val themeNames = arrayOf("Стандарт", "Liquid Glass", "OLED Чёрный", "🎄 Новый год", "Material 3")
        addAction(activity, root, "Стиль интерфейса: ${themeNames.getOrElse(MeowPrefs.themeStyle) { "Стандарт" }}", "Выберите тему оформления MeowTok") {
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Стиль оформления")
                .setItems(themeNames) { _, idx ->
                    MeowPrefs.setInt(MeowPrefs.THEME_STYLE, idx)
                    MeowNewYearOverlay.sync(activity)
                    dialog.dismiss()
                    show(activity)
                }.show()
        }

        // Accent color swatches row
        val swatchCard = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = MeowTheme.roundedCard(activity, 14)
            setPadding(dp(14), dp(10), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        swatchCard.addView(TextView(activity).apply {
            text = "Акцентный цвет"
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(8))
        })
        val swatchRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        for (col in MeowTheme.ACCENT_SWATCHES) {
            val dot = View(activity).apply {
                val selected = (MeowPrefs.accentColor == col)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(col)
                    if (selected) setStroke(dp(3), Color.WHITE)
                }
                layoutParams = LinearLayout.LayoutParams(dp(32), dp(32)).apply { rightMargin = dp(10) }
                setOnClickListener {
                    MeowPrefs.setInt(MeowPrefs.ACCENT_COLOR, col)
                    dialog.dismiss()
                    show(activity)
                }
            }
            swatchRow.addView(dot)
        }
        swatchCard.addView(swatchRow)
        root.addView(swatchCard)

        addToggle(activity, root, "🎄 Новогодний снег", "Падающие снежинки в новогодней теме", MeowPrefs.NEWYEAR_SNOW, true) { MeowNewYearOverlay.sync(activity) }
        addToggle(activity, root, "🎄 Новогодняя гирлянда", "Светящиеся огоньки в верхней части экрана", MeowPrefs.NEWYEAR_GARLAND, true) { MeowNewYearOverlay.sync(activity) }
        addToggle(activity, root, "🎄 Снежные шапки", "Снежная окантовка панели навигации", MeowPrefs.NEWYEAR_SNOWCAPS, true) { MeowNewYearOverlay.sync(activity) }
        addToggle(activity, root, "Анимация лайка (Morph)", "Эффектная анимация при двойном тапе", MeowPrefs.LIKE_MORPH, true)
        addToggle(activity, root, "Пыль при печати", "Мягкие частицы при наборе текста", MeowPrefs.TYPING_DUST, false)
        addToggle(activity, root, "120 Гц / Max Refresh Rate", "Разблокирует максимальную частоту экрана (ProMotion)", MeowPrefs.HIGH_REFRESH_RATE, true) {
            FunAndVisualsHook.applyToActivity(activity)
        }
        addToggle(activity, root, "Защита OLED от выгорания", "Микросдвиг статичных элементов интерфейса", MeowPrefs.OLED_BURNIN_GUARD, false)

        // ==================== 3. Регион и приватность ====================
        addSection(activity, root, "🌍 Регион и режим призрака")
        addToggle(activity, root, "Смена региона", "Подмена SIM/MCC/MNC и локали для ленты", MeowPrefs.REGION_ENABLED, false)
        addAction(activity, root, "Регион: ${MeowPrefs.regionCode} (${RegionHook.regionDisplayName(MeowPrefs.regionCode)})", "Выбрать страну для ленты рекомендаций") {
            val codes = RegionHook.REGIONS.keys.toTypedArray()
            val labels = codes.map { "$it — ${RegionHook.regionDisplayName(it)}" }.toTypedArray()
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Регион TikTok")
                .setItems(labels) { _, idx ->
                    MeowPrefs.setString(MeowPrefs.REGION_CODE, codes[idx])
                    MeowPrefs.setBool(MeowPrefs.REGION_ENABLED, true)
                    Toast.makeText(activity, "Регион: ${labels[idx]} (перезапустите MeowTok)", Toast.LENGTH_LONG).show()
                }.show()
        }
        addToggle(activity, root, "Призрак: просмотры историй", "Не отправлять отметку просмотра Story", MeowPrefs.GHOST_STORIES, false)
        addToggle(activity, root, "Призрак: визиты профиля", "Не отображаться в гостях профиля", MeowPrefs.GHOST_PROFILE, false)
        addToggle(activity, root, "Призрак: статус «печатает…»", "Скрыть индикатор набора в чатах", MeowPrefs.GHOST_TYPING, false)
        addToggle(activity, root, "Призрак: прочтение ЛС", "Не помечать входящие как прочитанные", MeowPrefs.GHOST_READ, false)
        addToggle(activity, root, "Призрак: статус «в сети»", "Скрывать онлайн-активность", MeowPrefs.GHOST_ONLINE, false)
        addToggle(activity, root, "Блокировать телеметрию", "Отключает фоновую аналитику и экономит трафик", MeowPrefs.BLOCK_TELEMETRY, true)
        addToggle(activity, root, "Открывать ссылки в браузере", "Внешние сайты открываются в системном браузере", MeowPrefs.EXTERNAL_BROWSER, false)

        // ==================== 4. Музыка и SponsorBlock ====================
        addSection(activity, root, "🎵 Музыка и SponsorBlock")
        addToggle(activity, root, "SponsorBlock для TikTok", "Автопропуск рекламных интеграций внутри видео", MeowPrefs.SPONSORBLOCK_ENABLED, true)
        addToggle(activity, root, "Уведомление о пропуске", "Короткий тост при пропуске рекламного сегмента", MeowPrefs.SPONSORBLOCK_TOAST, true)
        val ymCur = MeowPrefs.getString(MeowPrefs.YM_PLAYLIST_TITLE).ifEmpty { "не выбран" }
        addAction(activity, root, "Яндекс Музыка (плейлист: $ymCur)", "Вход в Яндекс ID и прямая загрузка MP3 в плейлист") {
            MusicSaveHook.openYandexSetup(activity)
        }
        val spCur = MeowPrefs.getString(MeowPrefs.SP_PLAYLIST_TITLE).ifEmpty { "не выбран" }
        addAction(activity, root, "Spotify (плейлист: $spCur)", "Прямое добавление в плейлист / Любимые треки без файлов") {
            MusicSaveHook.openSpotifySetup(activity)
        }

        // ==================== 5. Комментарии, Чат и Огоньки ====================
        addSection(activity, root, "💬 Комментарии, Чат и Огоньки")
        addToggle(activity, root, "Копирование комментариев", "Долгое нажатие на комментарий копирует его текст", MeowPrefs.COMMENT_COPY, true)
        addToggle(activity, root, "Точное время сообщений", "Показывает ЧЧ:мм · дд.мм в переписках", MeowPrefs.MESSAGE_EXACT_TIME, true)
        addToggle(activity, root, "Защита огоньков (Streaks)", "Напоминания о поддержании серии в ЛС", MeowPrefs.STREAK_GUARD, false)

        // ==================== 6. Фан и фишки ====================
        addSection(activity, root, "✨ Фан и фишки")
        addToggle(activity, root, "Motion Cues (анти-укачивание)", "Плавные точки по краям экрана для поездок в транспорте", MeowPrefs.MOTION_CUES, false) {
            FunAndVisualsHook.syncMotionCues(activity)
        }
        addToggle(activity, root, "Zero-G", "Эффект невесомости элементов интерфейса", MeowPrefs.ZERO_G, false)

        // ==================== 7. Оптимизация, Обновления и Отладка ====================
        addSection(activity, root, "⚡ Оптимизация и автообновление")
        addToggle(activity, root, "Ускоренный запуск", "Мгновенный запуск с экраном MeowTok без лишнего сплэша", MeowPrefs.FAST_LAUNCH, true)
        addToggle(activity, root, "Экономия трафика", "Ограничивает фоновую предзагрузку ленты без лагов", MeowPrefs.TRAFFIC_SAVER, false)
        addToggle(activity, root, "Автообновление MeowTok", "Автоматическая проверка свежих версий на GitHub", MeowPrefs.AUTO_UPDATE, true)
        addAction(activity, root, "Проверить обновления сейчас", "Текущая версия: v${MeowVersion.VERSION} (build ${MeowVersion.BUILD})") {
            MeowUpdater.checkNow(activity, silentIfUpToDate = false)
        }
        addAction(activity, root, "Экспорт настроек (JSON)", "Скопировать все настройки MeowTok в буфер обмена") {
            val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("MeowTok Settings", MeowPrefs.exportJson()))
            Toast.makeText(activity, "Настройки скопированы", Toast.LENGTH_SHORT).show()
        }
        addAction(activity, root, "Импорт настроек (JSON)", "Вставить ранее сохранённый конфиг MeowTok") {
            val et = EditText(activity).apply { hint = "{ ... }" }
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Импорт настроек")
                .setView(et)
                .setPositiveButton("Импортировать") { _, _ ->
                    val ok = MeowPrefs.importJson(et.text.toString())
                    Toast.makeText(activity, if (ok) "Настройки применены!" else "Неверный JSON", Toast.LENGTH_SHORT).show()
                    if (ok) { dialog.dismiss(); show(activity) }
                }
                .setNegativeButton("Отмена", null)
                .show()
        }
        addAction(activity, root, "Журнал событий", "Отладочный лог работы MeowTok") {
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Журнал MeowTok")
                .setMessage(MeowLogger.dump().ifEmpty { "Журнал пуст" })
                .setPositiveButton("Закрыть", null)
                .setNeutralButton("Очистить") { _, _ -> MeowLogger.clear() }
                .show()
        }
        addAction(activity, root, "Краш-лог", "Посмотреть последнюю зафиксированную ошибку") {
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Краш-лог MeowTok")
                .setMessage(MeowCrashCatch.lastCrash().ifEmpty { "Крашей не зафиксировано ✓" })
                .setPositiveButton("Закрыть", null)
                .setNeutralButton("Очистить") { _, _ -> MeowCrashCatch.clear() }
                .show()
        }
        addAction(activity, root, "Сбросить все настройки", "Вернуть параметры MeowTok по умолчанию") {
            AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Сбросить настройки?")
                .setMessage("Все настройки MeowTok будут возвращены к значениям по умолчанию.")
                .setPositiveButton("Сбросить") { _, _ ->
                    MeowPrefs.resetAll()
                    MeowNewYearOverlay.sync(activity)
                    dialog.dismiss()
                    Toast.makeText(activity, "Настройки сброшены", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Отмена", null)
                .show()
        }

        dialog.setContentView(container)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        dialog.show()
    }

    private fun addSection(ctx: Context, parent: LinearLayout, title: String) {
        val dp = { v: Int -> MeowTheme.dp(ctx, v) }
        parent.addView(TextView(ctx).apply {
            text = title.uppercase()
            setTextColor(MeowTheme.accent)
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), dp(18), dp(4), dp(7))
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
            background = MeowTheme.roundedCard(ctx, 15)
            setPadding(dp(14), dp(11), dp(12), dp(11))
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
            background = MeowTheme.roundedCard(ctx, 15)
            setPadding(dp(14), dp(12), dp(14), dp(12))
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
