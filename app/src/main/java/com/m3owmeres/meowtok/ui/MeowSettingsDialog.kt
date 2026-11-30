package com.m3owmeres.meowtok.ui

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.m3owmeres.meowtok.core.MeowAssets
import com.m3owmeres.meowtok.core.MeowCrashCatch
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowUpdater
import com.m3owmeres.meowtok.core.MeowVersion
import com.m3owmeres.meowtok.hooks.FloatingTabBarHook
import com.m3owmeres.meowtok.hooks.FunAndVisualsHook
import com.m3owmeres.meowtok.hooks.MusicSaveHook
import com.m3owmeres.meowtok.hooks.RegionHook
import com.m3owmeres.meowtok.theme.MeowNewYearOverlay
import com.m3owmeres.meowtok.theme.MeowTabIcons
import com.m3owmeres.meowtok.theme.MeowTheme

/**
 * Exact 1-to-1 Android port of iOS MeowTok's CLDSettingsViewController:
 * - Top ambient radial accent glow
 * - Home screen with sleeping-cat hero card, live "Поиск функций" search bar, and 2-column Bento tiles
 * - Section subpages with floating circular back button (←), page counter (1 / 8),
 *   grouped iOS rounded cards (MeowCardFrame with New Year snowcaps), and custom MeowSwitchView toggles
 */
object MeowSettingsDialog {

    private data class TileSpec(val id: String, val icon: String, val title: String, val sub: String)

    private val TILES = listOf(
        TileSpec("appearance", "🎨", "Оформление", "стиль, акцент, Новый год, 120 Гц"),
        TileSpec("feed", "🎬", "Лента и видео", "реклама, загрузки, скорость, даты"),
        TileSpec("region", "🌍", "Регион", "страна ленты и поиска"),
        TileSpec("privacy", "👁", "Приватность", "призрак, телеметрия, ссылки"),
        TileSpec("music", "🎵", "Музыка и блок", "Яндекс, Spotify, SponsorBlock"),
        TileSpec("chats", "💬", "Чаты", "комментарии, время ЛС, огонёк"),
        TileSpec("fun", "✨", "Смифно", "Motion Cues, Zero-G, эффекты"),
        TileSpec("mod", "⚙️", "Настройки мода", "обновления, экспорт, логи")
    )

    private data class SearchItem(val sectionId: String, val title: String, val sub: String)

    private val SEARCH_INDEX = listOf(
        SearchItem("appearance", "Стиль оформления (MeowTok / Liquid Glass / Nothing / Новый год)", "тема дизайн оформление"),
        SearchItem("appearance", "Акцентный цвет (Лаванда, Изумруд, Сирень, Небо, Янтарь, Графит)", "цвет палитра"),
        SearchItem("appearance", "🎄 Новогодний снег, гирлянда, снежные шапки", "новый год зима ёлка"),
        SearchItem("appearance", "120 Гц / Max Refresh Rate и защита OLED", "fps экран выгорание"),
        SearchItem("feed", "Убрать рекламу и пропуск LIVE", "реклама стримы"),
        SearchItem("feed", "Скачивание без водяного знака", "скачать видео фото mp3"),
        SearchItem("feed", "Автопрокрутка и скорость воспроизведения", "автоскролл 2x"),
        SearchItem("feed", "Точные даты, Анти-HDR, Заливка экрана, Чистый UI", "дата hdr fill"),
        SearchItem("region", "Смена региона (16 стран)", "страна сша германия казахстан"),
        SearchItem("privacy", "Режим призрака (истории, профиль, печать, прочтение, онлайн)", "невидимка призрак"),
        SearchItem("privacy", "Блокировать телеметрию и внешние ссылки в браузер", "трекинг браузер"),
        SearchItem("music", "Яндекс Музыка и Spotify (прямое добавление)", "песни плейлист музыка"),
        SearchItem("music", "SponsorBlock для TikTok", "спонсорблок пропуск рекламы"),
        SearchItem("chats", "Копирование комментариев и точное время сообщений", "чат лс огонёк"),
        SearchItem("fun", "Motion Cues (анти-укачивание) и Zero-G", "транспорт фан"),
        SearchItem("mod", "Автообновление, экспорт/импорт JSON, журнал и краш-лог", "обновление бэкап лог")
    )

    fun show(activity: Activity, initialPage: String? = null) {
        val dialog = Dialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val state = SheetState(activity, dialog, initialPage)
        state.render()
        dialog.setContentView(state.rootFrame)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        dialog.show()
    }

    private class SheetState(
        private val activity: Activity,
        private val dialog: Dialog,
        private var currentPage: String?
    ) {
        val rootFrame = FrameLayout(activity)
        private val dp = { v: Int -> MeowTheme.dp(activity, v) }
        private var searchQuery: String = ""

        fun render() {
            rootFrame.removeAllViews()
            rootFrame.setBackgroundColor(MeowTheme.bg)

            // 1. Subtle top ambient radial accent glow (exact iOS CLDSettingsViewController.glow)
            val glowView = View(activity).apply {
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(
                        MeowTheme.withAlpha(MeowTheme.accent, if (MeowTheme.isGlass) 0x55 else 0x36),
                        0x00000000
                    )
                )
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220), Gravity.TOP)
            }
            rootFrame.addView(glowView)

            // 2. Main scrollable column
            val scroll = ScrollView(activity).apply {
                isVerticalScrollBarEnabled = false
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }
            val content = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(22), dp(16), dp(38))
            }
            scroll.addView(content)
            rootFrame.addView(scroll)

            if (currentPage == null) {
                buildHome(content)
            } else {
                buildSubpage(content, currentPage!!)
            }
        }

        private fun buildHome(parent: LinearLayout) {
            // Top bar: close X button on right + design badge on left
            val topRow = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(14)
                }
            }
            topRow.addView(TextView(activity).apply {
                text = MeowTheme.DESIGN_NAMES[MeowTheme.style]
                setTextColor(MeowTheme.pillFg)
                textSize = 12f
                typeface = MeowTheme.displayFont(activity, bold = true)
                background = MeowTheme.pill(activity, MeowTheme.pillBg, 14)
                setPadding(dp(12), dp(5), dp(12), dp(5))
            })
            topRow.addView(View(activity).apply {
                layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
            })
            val closeBtn = TextView(activity).apply {
                text = "✕"
                setTextColor(MeowTheme.textPrimary)
                textSize = 15f
                gravity = Gravity.CENTER
                background = MeowTheme.roundedCard(activity, 18, MeowTheme.surface2, MeowTheme.borderStroke)
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
                setOnClickListener { dialog.dismiss() }
            }
            topRow.addView(closeBtn)
            parent.addView(topRow)

            // Hero card (exact iOS sleeping cat icon + rounded MeowTok branding)
            val heroCard = MeowCardFrame(activity, MeowTheme.cardRadiusDp, MeowTheme.cardBg).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(14)
                }
            }
            val heroRow = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(18), dp(16), dp(16))
            }
            val iconSz = dp(60)
            val catBmp = MeowAssets.roundedCatIcon(activity, iconSz, dp(17).toFloat())
            if (catBmp != null) {
                val halo = FrameLayout(activity).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(19).toFloat()
                        setColor(MeowTheme.withAlpha(MeowTheme.accent, 0x26))
                    }
                    setPadding(dp(3), dp(3), dp(3), dp(3))
                    layoutParams = LinearLayout.LayoutParams(iconSz + dp(6), iconSz + dp(6)).apply { rightMargin = dp(14) }
                }
                halo.addView(ImageView(activity).apply {
                    setImageBitmap(catBmp)
                    layoutParams = FrameLayout.LayoutParams(iconSz, iconSz)
                })
                heroRow.addView(halo)
            }
            val heroText = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            heroText.addView(TextView(activity).apply {
                text = "🐾 MeowTok"
                setTextColor(MeowTheme.textPrimary)
                textSize = 23f
                typeface = MeowTheme.displayFont(activity, bold = true)
            })
            heroText.addView(TextView(activity).apply {
                text = "v${MeowVersion.VERSION} · ${MeowVersion.EDITION} · ${MeowVersion.OWNER}"
                setTextColor(MeowTheme.textMuted)
                textSize = 12.5f
                typeface = MeowTheme.bodyFont(activity, bold = false)
                setPadding(0, dp(2), 0, 0)
            })
            heroRow.addView(heroText)
            heroCard.addView(heroRow)
            parent.addView(heroCard)

            // Search bar ("Поиск функций" — exact iOS CLDSettingsViewController.search)
            val searchContainer = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = MeowTheme.roundedCard(activity, 16, MeowTheme.surface2, MeowTheme.borderStroke)
                setPadding(dp(14), dp(2), dp(14), dp(2))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)).apply {
                    bottomMargin = dp(14)
                }
            }
            searchContainer.addView(TextView(activity).apply {
                text = "🔍"
                textSize = 14f
                setPadding(0, 0, dp(8), 0)
            })
            val resultsHost = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
            val gridHost = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

            val searchInput = EditText(activity).apply {
                hint = "Поиск функций…"
                setHintTextColor(MeowTheme.textMuted)
                setTextColor(MeowTheme.textPrimary)
                textSize = 14.5f
                typeface = MeowTheme.bodyFont(activity, bold = false)
                background = null
                isSingleLine = true
                setText(searchQuery)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                        searchQuery = s?.toString()?.trim().orEmpty()
                        rebuildSearchResults(resultsHost, gridHost)
                    }
                    override fun afterTextChanged(s: Editable?) {}
                })
            }
            searchContainer.addView(searchInput)
            parent.addView(searchContainer)

            parent.addView(resultsHost)
            parent.addView(gridHost)

            // Build 2-column Bento tile grid (exact iOS CLDMenuTile layout!)
            var i = 0
            while (i < TILES.size) {
                val row = LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = dp(10)
                    }
                }
                row.addView(buildBentoTile(TILES[i], addRightGap = true))
                if (i + 1 < TILES.size) {
                    row.addView(buildBentoTile(TILES[i + 1], addRightGap = false))
                } else {
                    row.addView(View(activity).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
                }
                gridHost.addView(row)
                i += 2
            }

            // Footer
            gridHost.addView(TextView(activity).apply {
                text = "MeowTok ${MeowVersion.VERSION} (build ${MeowVersion.BUILD}) · ${MeowVersion.OWNER}"
                setTextColor(MeowTheme.withAlpha(MeowTheme.textMuted, 0x99))
                textSize = 11.5f
                typeface = MeowTheme.bodyFont(activity, bold = false)
                gravity = Gravity.CENTER
                setPadding(0, dp(12), 0, dp(4))
            })

            rebuildSearchResults(resultsHost, gridHost)
        }

        private fun rebuildSearchResults(resultsHost: LinearLayout, gridHost: LinearLayout) {
            resultsHost.removeAllViews()
            if (searchQuery.isEmpty()) {
                resultsHost.visibility = View.GONE
                gridHost.visibility = View.VISIBLE
                return
            }
            gridHost.visibility = View.GONE
            resultsHost.visibility = View.VISIBLE
            val q = searchQuery.lowercase()
            val hits = SEARCH_INDEX.filter { it.title.lowercase().contains(q) || it.sub.lowercase().contains(q) }
            if (hits.isEmpty()) {
                resultsHost.addView(TextView(activity).apply {
                    text = "Ничего не найдено по запросу «$searchQuery»"
                    setTextColor(MeowTheme.textMuted)
                    textSize = 14f
                    typeface = MeowTheme.bodyFont(activity)
                    gravity = Gravity.CENTER
                    setPadding(0, dp(26), 0, dp(26))
                })
                return
            }
            val group = newGroupCard()
            hits.forEachIndexed { idx, h ->
                addActionRow(group, h.title, "Открыть раздел →", showDivider = idx < hits.lastIndex) {
                    currentPage = h.sectionId
                    render()
                }
            }
            resultsHost.addView(group.first)
        }

        private fun buildBentoTile(spec: TileSpec, addRightGap: Boolean): View {
            val card = MeowCardFrame(activity, MeowTheme.cardRadiusDp - 2, MeowTheme.cardBg).apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(132), 1f).apply {
                    if (addRightGap) rightMargin = dp(10)
                }
            }
            val inner = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(14), dp(14), dp(12))
            }
            val top = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            top.addView(makeSparkChip(activity, spec.icon, 40))
            top.addView(View(activity).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
            top.addView(TextView(activity).apply {
                text = "›"
                setTextColor(MeowTheme.withAlpha(MeowTheme.textMuted, 0x88))
                textSize = 18f
            })
            inner.addView(top)

            inner.addView(TextView(activity).apply {
                text = spec.title
                setTextColor(MeowTheme.textPrimary)
                textSize = 15.5f
                typeface = MeowTheme.displayFont(activity, bold = true)
                maxLines = 1
                setPadding(0, dp(10), 0, dp(2))
            })
            inner.addView(TextView(activity).apply {
                text = spec.sub
                setTextColor(MeowTheme.textMuted)
                textSize = 11.5f
                typeface = MeowTheme.bodyFont(activity, bold = false)
                maxLines = 2
            })

            card.addView(inner)
            card.attachMeowPressSpring {
                currentPage = spec.id
                render()
            }
            return card
        }

        private fun buildSubpage(parent: LinearLayout, pageId: String) {
            val pageIdx = TILES.indexOfFirst { it.id == pageId }.coerceAtLeast(0)
            val spec = TILES[pageIdx]

            // Top subpage navigation bar (floating circular back button ← + title + "1 / 8" pill)
            val nav = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(16)
                }
            }
            val backBtn = TextView(activity).apply {
                text = "←"
                setTextColor(MeowTheme.textPrimary)
                textSize = 18f
                typeface = MeowTheme.displayFont(activity, bold = true)
                gravity = Gravity.CENTER
                background = MeowTheme.roundedCard(activity, 20, MeowTheme.surface2, MeowTheme.borderStroke)
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply { rightMargin = dp(12) }
                setOnClickListener {
                    currentPage = null
                    render()
                }
            }
            nav.addView(backBtn)
            nav.addView(TextView(activity).apply {
                text = spec.title
                setTextColor(MeowTheme.textPrimary)
                textSize = 21f
                typeface = MeowTheme.displayFont(activity, bold = true)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            nav.addView(TextView(activity).apply {
                text = "${pageIdx + 1} / ${TILES.size}"
                setTextColor(MeowTheme.pillFg)
                textSize = 12f
                typeface = MeowTheme.displayFont(activity, bold = true)
                background = MeowTheme.pill(activity, MeowTheme.pillBg, 14)
                setPadding(dp(10), dp(4), dp(10), dp(4))
            })
            parent.addView(nav)

            when (pageId) {
                "appearance" -> buildAppearancePage(parent)
                "feed" -> buildFeedPage(parent)
                "region" -> buildRegionPage(parent)
                "privacy" -> buildPrivacyPage(parent)
                "music" -> buildMusicPage(parent)
                "chats" -> buildChatsPage(parent)
                "fun" -> buildFunPage(parent)
                "mod" -> buildModPage(parent)
            }
        }

        private fun buildAppearancePage(parent: LinearLayout) {
            // Live mini floating-tabbar preview card (exact iOS CLDNewYearMakeLivePreviewView counterpart!)
            val previewWrap = MeowCardFrame(activity, MeowTheme.cardRadiusDp - 2, MeowTheme.surface2).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(12)
                }
            }
            val previewCol = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(14), dp(14), dp(12))
            }
            previewCol.addView(TextView(activity).apply {
                text = "Предпросмотр · ${MeowTheme.DESIGN_NAMES[MeowTheme.style]}"
                setTextColor(MeowTheme.textMuted)
                textSize = 11.5f
                typeface = MeowTheme.bodyFont(activity, bold = true)
                setPadding(0, 0, 0, dp(8))
            })
            val miniBar = MeowCardFrame(activity, 24, MeowTheme.cardBg).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
            }
            val miniRow = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(6), dp(8), dp(6))
            }
            // Active "Главная" pill
            val homePill = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                background = MeowTheme.pill(activity, MeowTheme.pillBg, 20)
                setPadding(dp(10), dp(6), dp(12), dp(6))
                layoutParams = LinearLayout.LayoutParams(0, dp(38), 1.7f)
                addView(ImageView(activity).apply {
                    setImageBitmap(MeowTabIcons.tabIcon(0, true, dp(20)))
                    layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply { rightMargin = dp(5) }
                })
                addView(TextView(activity).apply {
                    text = "Главная"
                    setTextColor(MeowTheme.pillFg)
                    textSize = 12f
                    typeface = MeowTheme.displayFont(activity, bold = true)
                })
            }
            miniRow.addView(homePill)
            miniRow.addView(ImageView(activity).apply {
                setImageBitmap(MeowTabIcons.tabIcon(1, false, dp(22)))
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f)
            })
            miniRow.addView(TextView(activity).apply {
                text = "+"
                textSize = 20f
                setTextColor(if (MeowTheme.isNewYear) Color.WHITE else MeowTheme.pillFg)
                typeface = MeowTheme.displayFont(activity, bold = true)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(12).toFloat()
                    setColor(if (MeowTheme.isNewYear) 0xFF8BE9B5.toInt() else MeowTheme.pillBg)
                }
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(34))
            })
            miniRow.addView(ImageView(activity).apply {
                setImageBitmap(MeowTabIcons.tabIcon(2, false, dp(22)))
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f)
            })
            miniRow.addView(ImageView(activity).apply {
                val cat = MeowAssets.roundedCatIcon(activity, dp(24), dp(12).toFloat())
                if (cat != null) setImageBitmap(cat) else setImageBitmap(MeowTabIcons.tabIcon(3, false, dp(22)))
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f)
            })
            miniBar.addView(miniRow)
            previewCol.addView(miniBar)
            previewWrap.addView(previewCol)
            parent.addView(previewWrap)

            addGroupHeader(parent, "СТИЛЬ ИНТЕРФЕЙСА И ТАББАР")
            val gStyle = newGroupCard()
            addActionRow(gStyle, "Дизайн: ${MeowTheme.DESIGN_NAMES[MeowTheme.style]}", "MeowTok · Liquid Glass · Nothing UI · 🎄 Новый год", showDivider = true) {
                AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Стиль интерфейса")
                    .setItems(MeowTheme.DESIGN_NAMES) { _, idx ->
                        MeowPrefs.setInt(MeowPrefs.THEME_STYLE, idx)
                        MeowTabIcons.clearCache()
                        MeowNewYearOverlay.sync(activity)
                        FloatingTabBarHook.sync(activity)
                        render()
                    }.show()
            }
            addToggleRow(gStyle, "Плавающий таббар MeowTok", "Капсульный нижний бар с иконками как в iOS", MeowPrefs.FLOATING_TABBAR, true, true) {
                FloatingTabBarHook.sync(activity)
            }
            addToggleRow(gStyle, "Шрифт Nunito во всём TikTok", "Фирменный скруглённый шрифт MeowTok везде", MeowPrefs.GLOBAL_FONT, true, false)
            parent.addView(gStyle.first)

            // Exact 6 iOS Accent Presets selector
            addGroupHeader(parent, if (MeowTheme.isNewYear) "НОВОГОДНЯЯ ПАЛИТРА" else "АКЦЕНТНЫЙ ЦВЕТ (КАК В iOS)")
            val palCard = MeowCardFrame(activity, MeowTheme.groupRadiusDp, MeowTheme.cardBg).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(12)
                }
            }
            val palCol = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(14), dp(14), dp(14))
            }
            val list = if (MeowTheme.isNewYear) MeowTheme.NEWYEAR_PALETTES else MeowTheme.ACCENT_PRESETS
            val selectedIdx = if (MeowTheme.isNewYear) MeowPrefs.newYearPalette else MeowPrefs.accentPreset
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            list.forEachIndexed { idx, tok ->
                val isSel = idx == selectedIdx
                val swatch = FrameLayout(activity).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(tok.accentBright)
                        if (isSel) setStroke(dp(3), Color.WHITE)
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply { rightMargin = dp(10) }
                    setOnClickListener {
                        if (MeowTheme.isNewYear) MeowPrefs.setInt(MeowPrefs.NEWYEAR_PALETTE, idx)
                        else MeowPrefs.setInt(MeowPrefs.ACCENT_PRESET, idx)
                        MeowTabIcons.clearCache()
                        MeowNewYearOverlay.sync(activity)
                        FloatingTabBarHook.sync(activity)
                        render()
                    }
                }
                row.addView(swatch)
            }
            palCol.addView(row)
            palCol.addView(TextView(activity).apply {
                text = "Выбрано: ${list.getOrElse(selectedIdx) { list.first() }.name}"
                setTextColor(MeowTheme.textMuted)
                textSize = 12.5f
                typeface = MeowTheme.bodyFont(activity)
                setPadding(0, dp(8), 0, 0)
            })
            palCard.addView(palCol)
            parent.addView(palCard)

            addGroupHeader(parent, "🎄 НОВОГОДНИЕ ЭФФЕКТЫ")
            val gNY = newGroupCard()
            addToggleRow(gNY, "Падающий снег", "Плавные снежинки поверх экрана", MeowPrefs.NEWYEAR_SNOW, true, true) { MeowNewYearOverlay.sync(activity) }
            addToggleRow(gNY, "Светящаяся гирлянда", "Разноцветные огоньки в верхней части экрана", MeowPrefs.NEWYEAR_GARLAND, true, true) { MeowNewYearOverlay.sync(activity) }
            addToggleRow(gNY, "Снежные шапки", "Снежная окантовка карточек и таббара", MeowPrefs.NEWYEAR_SNOWCAPS, true, false) {
                MeowNewYearOverlay.sync(activity)
                render()
            }
            parent.addView(gNY.first)

            addGroupHeader(parent, "ЭКРАН И АНИМАЦИИ")
            val gDisp = newGroupCard()
            addToggleRow(gDisp, "120 Гц / Max Refresh Rate", "Разблокирует максимальную частоту экрана", MeowPrefs.HIGH_REFRESH_RATE, true, true) {
                FunAndVisualsHook.applyToActivity(activity)
            }
            addToggleRow(gDisp, "Анимация лайка (Morph)", "Праздничная/акцентная анимация двойного тапа", MeowPrefs.LIKE_MORPH, true, true)
            addToggleRow(gDisp, "Пыль при печати", "Мягкие частицы при вводе текста", MeowPrefs.TYPING_DUST, false, true)
            addToggleRow(gDisp, "Защита OLED от выгорания", "Микросдвиг статичных элементов интерфейса", MeowPrefs.OLED_BURNIN_GUARD, false, false)
            parent.addView(gDisp.first)
        }

        private fun buildFeedPage(parent: LinearLayout) {
            addGroupHeader(parent, "РЕКЛАМА И ЗАГРУЗКИ")
            val g1 = newGroupCard()
            addToggleRow(g1, "Убрать рекламу", "Блокирует рекламные ролики, баннеры и сплэш", MeowPrefs.NO_ADS, true, true)
            addToggleRow(g1, "Скачивание без водяного знака", "Сохраняет HD видео, фото и MP3 в галерею", MeowPrefs.NO_WATERMARK, true, true)
            addToggleRow(g1, "Разблокировать скачивание", "Снимает запрет автора на сохранение", MeowPrefs.UNLOCK_DOWNLOAD, true, false)
            parent.addView(g1.first)

            addGroupHeader(parent, "ВОСПРОИЗВЕДЕНИЕ")
            val g2 = newGroupCard()
            addToggleRow(g2, "Автопрокрутка ленты", "Перелистывает видео после окончания", MeowPrefs.AUTO_SCROLL, false, true)
            addToggleRow(g2, "Запомнить скорость", "Сохраняет скорость между видео", MeowPrefs.REMEMBER_SPEED, true, true)
            addActionRow(g2, "Скорость по умолчанию: ${MeowPrefs.playbackSpeed}x", "Нажмите чтобы выбрать (1.0x – 3.0x)", showDivider = true) {
                val speeds = arrayOf("1.0x", "1.25x", "1.5x", "2.0x", "3.0x")
                val vals = floatArrayOf(1.0f, 1.25f, 1.5f, 2.0f, 3.0f)
                AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Скорость воспроизведения")
                    .setItems(speeds) { _, idx ->
                        MeowPrefs.setFloat(MeowPrefs.PLAYBACK_SPEED, vals[idx])
                        render()
                    }.show()
            }
            addToggleRow(g2, "Пропускать прямые эфиры (LIVE)", "Скрывает стримы из ленты", MeowPrefs.SKIP_LIVE, false, true)
            addToggleRow(g2, "Точные даты публикации", "Формат дд.мм.гггг ЧЧ:мм", MeowPrefs.EXACT_DATES, true, true)
            addToggleRow(g2, "Анти-HDR", "Отключает ослепляющую яркость HDR", MeowPrefs.ANTI_HDR, false, true) {
                FunAndVisualsHook.applyToActivity(activity)
            }
            addToggleRow(g2, "Заливка экрана (Fill)", "Заполняет экран без чёрных полос", MeowPrefs.FILL_SCREEN, false, true)
            addToggleRow(g2, "Чистый интерфейс", "Скрывает подписи и лишние кнопки поверх видео", MeowPrefs.CLEAN_UI, false, false)
            parent.addView(g2.first)
        }

        private fun buildRegionPage(parent: LinearLayout) {
            addGroupHeader(parent, "СМЕНА РЕГИОНА")
            val g = newGroupCard()
            addToggleRow(g, "Подмена региона", "Меняет SIM/MCC/MNC и локаль для ленты", MeowPrefs.REGION_ENABLED, false, true)
            addActionRow(g, "Страна: ${MeowPrefs.regionCode} — ${RegionHook.regionDisplayName(MeowPrefs.regionCode)}", "Выберите регион рекомендаций (16 стран)", showDivider = false) {
                val codes = RegionHook.REGIONS.keys.toTypedArray()
                val labels = codes.map { "$it — ${RegionHook.regionDisplayName(it)}" }.toTypedArray()
                AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Выбор региона")
                    .setItems(labels) { _, idx ->
                        MeowPrefs.setString(MeowPrefs.REGION_CODE, codes[idx])
                        MeowPrefs.setBool(MeowPrefs.REGION_ENABLED, true)
                        Toast.makeText(activity, "Регион ${codes[idx]} применён (перезапустите MeowTok)", Toast.LENGTH_LONG).show()
                        render()
                    }.show()
            }
            parent.addView(g.first)
        }

        private fun buildPrivacyPage(parent: LinearLayout) {
            addGroupHeader(parent, "РЕЖИМ ПРИЗРАКА")
            val g1 = newGroupCard()
            addToggleRow(g1, "Скрыть просмотры историй", "Не отправлять отметку просмотра Story", MeowPrefs.GHOST_STORIES, false, true)
            addToggleRow(g1, "Скрыть визиты профиля", "Не отображаться в гостях профиля", MeowPrefs.GHOST_PROFILE, false, true)
            addToggleRow(g1, "Скрыть «печатает…»", "Не показывать статус набора в чатах", MeowPrefs.GHOST_TYPING, false, true)
            addToggleRow(g1, "Скрыть прочтение ЛС", "Сообщения остаются непрочитанными", MeowPrefs.GHOST_READ, false, true)
            addToggleRow(g1, "Скрыть статус «в сети»", "Скрывает активность и время визита", MeowPrefs.GHOST_ONLINE, false, false)
            parent.addView(g1.first)

            addGroupHeader(parent, "СЕТЬ И ССЫЛКИ")
            val g2 = newGroupCard()
            addToggleRow(g2, "Блокировать телеметрию", "Отключает трекинг и экономит трафик", MeowPrefs.BLOCK_TELEMETRY, true, true)
            addToggleRow(g2, "Открывать ссылки в браузере", "Внешние сайты открываются в системном браузере", MeowPrefs.EXTERNAL_BROWSER, false, false)
            parent.addView(g2.first)
        }

        private fun buildMusicPage(parent: LinearLayout) {
            addGroupHeader(parent, "ДОБАВЛЕНИЕ ТРЕКОВ В ПЛЕЙЛИСТЫ")
            val g1 = newGroupCard()
            val ymCur = MeowPrefs.getString(MeowPrefs.YM_PLAYLIST_TITLE).ifEmpty { "не выбран" }
            addActionRow(g1, "Яндекс Музыка", "Плейлист: $ymCur · прямая загрузка MP3", showDivider = true) {
                MusicSaveHook.openYandexSetup(activity)
            }
            val spCur = MeowPrefs.getString(MeowPrefs.SP_PLAYLIST_TITLE).ifEmpty { "не выбран" }
            addActionRow(g1, "Spotify", "Плейлист: $spCur · прямое добавление без файлов", showDivider = false) {
                MusicSaveHook.openSpotifySetup(activity)
            }
            parent.addView(g1.first)

            addGroupHeader(parent, "SPONSORBLOCK ДЛЯ TIKTOK")
            val g2 = newGroupCard()
            addToggleRow(g2, "SponsorBlock", "Автопропуск рекламных интеграций внутри видео", MeowPrefs.SPONSORBLOCK_ENABLED, true, true)
            addToggleRow(g2, "Уведомление о пропуске", "Показывать тост при пропуске рекламы", MeowPrefs.SPONSORBLOCK_TOAST, true, false)
            parent.addView(g2.first)
        }

        private fun buildChatsPage(parent: LinearLayout) {
            addGroupHeader(parent, "КОММЕНТАРИИ, ЧАТЫ И ОГОНЁК")
            val g = newGroupCard()
            addToggleRow(g, "Копирование комментариев", "Долгое нажатие копирует текст комментария", MeowPrefs.COMMENT_COPY, true, true)
            addToggleRow(g, "Точное время сообщений", "Отображает ЧЧ:мм · дд.мм в ЛС", MeowPrefs.MESSAGE_EXACT_TIME, true, true)
            addToggleRow(g, "Защита огоньков (Streaks)", "Напоминание о продлении серии в чатах", MeowPrefs.STREAK_GUARD, false, false)
            parent.addView(g.first)
        }

        private fun buildFunPage(parent: LinearLayout) {
            addGroupHeader(parent, "СМИФНО И ФИШКИ")
            val g = newGroupCard()
            addToggleRow(g, "Motion Cues (анти-укачивание)", "Плавные точки по краям экрана в транспорте", MeowPrefs.MOTION_CUES, false, true) {
                FunAndVisualsHook.syncMotionCues(activity)
            }
            addToggleRow(g, "Zero-G", "Невесомость элементов интерфейса", MeowPrefs.ZERO_G, false, true)
            addToggleRow(g, "Тактильный отклик в бит", "Лёгкая вибрация под ритм трека", MeowPrefs.BEAT_HAPTICS, false, false)
            parent.addView(g.first)
        }

        private fun buildModPage(parent: LinearLayout) {
            addGroupHeader(parent, "ОПТИМИЗАЦИЯ И АВТООБНОВЛЕНИЕ")
            val g1 = newGroupCard()
            addToggleRow(g1, "Ускоренный запуск", "Быстрый старт сразу на экран MeowTok", MeowPrefs.FAST_LAUNCH, true, true)
            addToggleRow(g1, "Экономия трафика", "Ограничивает фоновую предзагрузку ленты", MeowPrefs.TRAFFIC_SAVER, false, true)
            addToggleRow(g1, "Автообновление MeowTok", "Проверка новых релизов на GitHub", MeowPrefs.AUTO_UPDATE, true, true)
            addActionRow(g1, "Проверить обновления сейчас", "Текущая версия: v${MeowVersion.VERSION} (build ${MeowVersion.BUILD})", showDivider = false) {
                MeowUpdater.checkNow(activity, silentIfUpToDate = false)
            }
            parent.addView(g1.first)

            addGroupHeader(parent, "БЭКАП И ОТЛАДКА")
            val g2 = newGroupCard()
            addActionRow(g2, "Экспорт настроек (JSON)", "Скопировать настройки в буфер обмена", showDivider = true) {
                val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("MeowTok Settings", MeowPrefs.exportJson()))
                Toast.makeText(activity, "Настройки скопированы", Toast.LENGTH_SHORT).show()
            }
            addActionRow(g2, "Импорт настроек (JSON)", "Вставить сохранённый конфиг", showDivider = true) {
                val et = EditText(activity).apply { hint = "{ ... }" }
                AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Импорт настроек")
                    .setView(et)
                    .setPositiveButton("Применить") { _, _ ->
                        val ok = MeowPrefs.importJson(et.text.toString())
                        Toast.makeText(activity, if (ok) "Настройки применены" else "Неверный JSON", Toast.LENGTH_SHORT).show()
                        if (ok) render()
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            }
            addActionRow(g2, "Журнал событий", "Посмотреть последние логи работы MeowTok", showDivider = true) {
                AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Журнал MeowTok")
                    .setMessage(MeowLogger.dump().ifEmpty { "Журнал пуст" })
                    .setPositiveButton("Закрыть", null)
                    .setNeutralButton("Очистить") { _, _ -> MeowLogger.clear() }
                    .show()
            }
            addActionRow(g2, "Краш-лог", "Последняя перехваченная ошибка", showDivider = true) {
                AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Краш-лог MeowTok")
                    .setMessage(MeowCrashCatch.lastCrash().ifEmpty { "Крашей не зафиксировано ✓" })
                    .setPositiveButton("Закрыть", null)
                    .setNeutralButton("Очистить") { _, _ -> MeowCrashCatch.clear() }
                    .show()
            }
            addActionRow(g2, "Сбросить все настройки", "Вернуть значения по умолчанию", showDivider = false) {
                AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Сбросить настройки?")
                    .setMessage("Все настройки MeowTok вернутся к стандартным.")
                    .setPositiveButton("Сбросить") { _, _ ->
                        MeowPrefs.resetAll()
                        MeowNewYearOverlay.sync(activity)
                        render()
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            }
            parent.addView(g2.first)
        }

        private fun addGroupHeader(parent: LinearLayout, title: String) {
            parent.addView(TextView(activity).apply {
                text = title
                setTextColor(MeowTheme.accent)
                textSize = 11.5f
                typeface = MeowTheme.displayFont(activity, bold = true)
                setPadding(dp(6), dp(14), dp(6), dp(7))
            })
        }

        private fun newGroupCard(): Pair<MeowCardFrame, LinearLayout> {
            val frame = MeowCardFrame(activity, MeowTheme.groupRadiusDp, MeowTheme.cardBg).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(8)
                }
            }
            val col = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
            frame.addView(col)
            return frame to col
        }

        private fun addToggleRow(
            group: Pair<MeowCardFrame, LinearLayout>,
            title: String,
            sub: String,
            key: String,
            def: Boolean,
            showDivider: Boolean,
            onChange: ((Boolean) -> Unit)? = null
        ) {
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(58)
                setPadding(dp(16), dp(10), dp(14), dp(10))
            }
            val texts = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(10) }
            }
            texts.addView(TextView(activity).apply {
                text = title
                setTextColor(MeowTheme.textPrimary)
                textSize = 15f
                typeface = MeowTheme.displayFont(activity, bold = true)
            })
            texts.addView(TextView(activity).apply {
                text = sub
                setTextColor(MeowTheme.textMuted)
                textSize = 12f
                typeface = MeowTheme.bodyFont(activity, bold = false)
            })
            val sw = MeowSwitchView(activity, MeowPrefs.getBool(key, def)) { checked ->
                MeowPrefs.setBool(key, checked)
                onChange?.invoke(checked)
            }
            row.addView(texts)
            row.addView(sw)
            row.setOnClickListener { sw.toggle() }
            group.second.addView(row)
            if (showDivider) addDivider(group.second)
        }

        private fun addActionRow(
            group: Pair<MeowCardFrame, LinearLayout>,
            title: String,
            sub: String,
            showDivider: Boolean,
            onClick: () -> Unit
        ) {
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(58)
                setPadding(dp(16), dp(10), dp(14), dp(10))
                setOnClickListener { onClick() }
            }
            val texts = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(8) }
            }
            texts.addView(TextView(activity).apply {
                text = title
                setTextColor(MeowTheme.textPrimary)
                textSize = 15f
                typeface = MeowTheme.displayFont(activity, bold = true)
            })
            texts.addView(TextView(activity).apply {
                text = sub
                setTextColor(MeowTheme.textMuted)
                textSize = 12f
                typeface = MeowTheme.bodyFont(activity, bold = false)
            })
            row.addView(texts)
            row.addView(TextView(activity).apply {
                text = "›"
                setTextColor(MeowTheme.textMuted)
                textSize = 20f
            })
            group.second.addView(row)
            if (showDivider) addDivider(group.second)
        }

        private fun addDivider(col: LinearLayout) {
            col.addView(View(activity).apply {
                setBackgroundColor(MeowTheme.borderStroke)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1).coerceAtLeast(1)).apply {
                    leftMargin = dp(16)
                }
            })
        }
    }
}
