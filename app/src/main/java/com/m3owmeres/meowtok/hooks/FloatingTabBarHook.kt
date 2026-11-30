package com.m3owmeres.meowtok.hooks

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.m3owmeres.meowtok.core.MeowAssets
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.theme.MeowTabIcons
import com.m3owmeres.meowtok.theme.MeowTheme
import com.m3owmeres.meowtok.ui.MeowCardFrame
import com.m3owmeres.meowtok.ui.MeowSettingsDialog

/**
 * 1-to-1 Android port of iOS MeowTok's floating capsule bottom TabBar (CLDM3Hook.x + CLDNewYearTheme.x):
 * - Floating pill capsule at the bottom of TikTok (with sculpted wavy snowcap in New Year theme!)
 * - Active tab grows into a tonal pill with bold rounded Nunito label (Главная, Друзья, Входящие, Профиль)
 * - Festive multi-color vector icons in New Year theme (snowy chalet, Santa-hat friends, gift inbox, Santa profile)
 * - Rounded square mint/accent "+" create button in the center
 * - Long-press on Profile tab opens MeowTok Settings directly (just like iOS MeowTok!)
 * - Automatically syncs visibility & taps with TikTok's real underlying bottom bar!
 */
object FloatingTabBarHook {
    private const val BAR_TAG = "meowtok_floating_tabbar"

    fun sync(activity: Activity) {
        val decor = activity.window?.decorView as? ViewGroup ?: return
        val existing = decor.findViewWithTag<View>(BAR_TAG)

        if (!MeowPrefs.floatingTabBar) {
            if (existing != null) {
                decor.removeView(existing)
                restoreStockTabBar(decor)
            }
            return
        }

        val stockBar = findStockBottomTabBar(activity, decor)
        if (stockBar == null) {
            existing?.visibility = View.GONE
            return
        }

        val visible = stockBar.visibility == View.VISIBLE && stockBar.alpha > 0.05f && stockBar.isShown
        if (!visible) {
            existing?.visibility = View.GONE
            return
        }

        val tabs = collectTabChildren(stockBar)
        if (tabs.size < 4) {
            existing?.visibility = View.GONE
            return
        }

        // Hide stock tab visuals softly while keeping layout/click targets intact
        stockBar.setTag(0x5E07B4A1, true)
        for (child in tabs) child.alpha = 0f
        stockBar.setBackgroundColor(Color.TRANSPARENT)

        val dp = { v: Int -> MeowTheme.dp(activity, v) }
        val barView = (existing as? MeowTabBarCapsule) ?: MeowTabBarCapsule(activity).also {
            it.tag = BAR_TAG
            val lp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(60),
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            ).apply {
                leftMargin = dp(12)
                rightMargin = dp(12)
                bottomMargin = navBarInset(activity) + dp(8)
            }
            decor.addView(it, lp)
        }
        barView.visibility = View.VISIBLE
        barView.bind(activity, tabs)
    }

    private fun restoreStockTabBar(root: ViewGroup) {
        val q = ArrayDeque<View>()
        q.add(root)
        while (q.isNotEmpty()) {
            val v = q.removeFirst()
            if (v.getTag(0x5E07B4A1) == true && v is ViewGroup) {
                for (i in 0 until v.childCount) v.getChildAt(i).alpha = 1f
                v.setTag(0x5E07B4A1, null)
            }
            if (v is ViewGroup) {
                for (i in 0 until v.childCount) q.add(v.getChildAt(i))
            }
        }
    }

    /** Resiliently locates TikTok's real bottom tab container across all Android TikTok versions. */
    private fun findStockBottomTabBar(activity: Activity, decor: ViewGroup): ViewGroup? {
        val dm = activity.resources.displayMetrics
        val minH = MeowTheme.dp(activity, 40)
        val maxH = MeowTheme.dp(activity, 96)
        val minW = (dm.widthPixels * 0.82f).toInt()
        val loc = IntArray(2)

        var best: ViewGroup? = null
        val q = ArrayDeque<View>()
        q.add(decor)
        var visited = 0
        while (q.isNotEmpty() && visited < 450) {
            visited++
            val v = q.removeFirst()
            if (v.tag == BAR_TAG) continue
            if (v is ViewGroup) {
                val cls = v.javaClass.name.lowercase()
                val w = v.width
                val h = v.height
                if (w >= minW && h in minH..maxH && v.childCount in 4..6) {
                    v.getLocationOnScreen(loc)
                    val bottom = loc[1] + h
                    if (bottom >= dm.heightPixels - MeowTheme.dp(activity, 90)) {
                        if (cls.contains("tab") || cls.contains("bottom") || cls.contains("nav") || v.childCount == 5) {
                            best = v
                            if (cls.contains("tab") || cls.contains("bottom")) break
                        }
                    }
                }
                for (i in 0 until v.childCount) q.add(v.getChildAt(i))
            }
        }
        return best
    }

    private fun collectTabChildren(bar: ViewGroup): List<View> {
        val out = ArrayList<View>(bar.childCount)
        for (i in 0 until bar.childCount) {
            val ch = bar.getChildAt(i)
            if (ch.visibility == View.VISIBLE && ch.width > 10) out.add(ch)
        }
        return out
    }

    private fun navBarInset(activity: Activity): Int {
        val id = activity.resources.getIdentifier("navigation_bar_height", "dimen", "android")
        return if (id > 0) activity.resources.getDimensionPixelSize(id) else MeowTheme.dp(activity, 18)
    }

    private class MeowTabBarCapsule(private val act: Activity) : FrameLayout(act) {
        private var selectedIdx = 0
        private var lastThemeSig = ""
        private val row = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        private var card: MeowCardFrame? = null
        private var boundTabs: List<View> = emptyList()

        private val LABELS = arrayOf("Главная", "Друзья", "+", "Входящие", "Профиль")

        fun bind(activity: Activity, tabs: List<View>) {
            boundTabs = tabs
            // Detect currently selected tab from stock views if available
            tabs.forEachIndexed { idx, v ->
                if (v.isSelected && idx != 2) selectedIdx = idx
            }
            val sig = "${MeowTheme.style}_${MeowTheme.accent}_${MeowPrefs.newYearPalette}_${MeowPrefs.newYearSnowcaps}_${selectedIdx}_${tabs.size}"
            if (sig == lastThemeSig && card != null) return
            lastThemeSig = sig
            rebuild(activity)
        }

        private fun rebuild(activity: Activity) {
            removeAllViews()
            val dp = { v: Int -> MeowTheme.dp(activity, v) }
            val bgCol = when (MeowTheme.style) {
                MeowTheme.DESIGN_NEW_YEAR -> MeowTheme.withAlpha(MeowTheme.tokens.surface, 0xF2)
                MeowTheme.DESIGN_GLASS -> 0xB8181628.toInt()
                MeowTheme.DESIGN_NOTHING -> 0xF20D0D0D.toInt()
                else -> MeowTheme.withAlpha(MeowTheme.tokens.surface, 0xF2)
            }
            val frame = MeowCardFrame(activity, 28, bgCol).apply {
                elevation = dp(14).toFloat()
                layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }
            row.removeAllViews()
            row.setPadding(dp(8), dp(6), dp(8), dp(6))

            val count = boundTabs.size.coerceAtMost(5)
            val plusPos = if (count == 5) 2 else -1

            for (i in 0 until count) {
                if (i == plusPos) {
                    // Exact iOS rounded-square "+" pill button (mint/accent)
                    val plusBg = if (MeowTheme.isNewYear) 0xFF8BE9B5.toInt() else MeowTheme.pillBg
                    val plusFg = if (MeowTheme.isNewYear) 0xFFFFFFFF.toInt() else MeowTheme.pillFg
                    val plus = TextView(activity).apply {
                        text = "+"
                        textSize = 24f
                        setTextColor(plusFg)
                        typeface = MeowTheme.displayFont(activity, bold = true)
                        gravity = Gravity.CENTER
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = dp(15).toFloat()
                            setColor(plusBg)
                        }
                        layoutParams = LinearLayout.LayoutParams(dp(48), dp(42)).apply {
                            leftMargin = dp(4)
                            rightMargin = dp(4)
                        }
                        setOnClickListener { boundTabs.getOrNull(i)?.performClick() }
                    }
                    row.addView(plus)
                    continue
                }

                val role = when {
                    i == 0 -> 0
                    i == 1 -> 1
                    i == count - 1 -> 3
                    else -> 2
                }
                val isSel = (i == selectedIdx)
                val label = when (role) {
                    0 -> "Главная"
                    1 -> "Друзья"
                    2 -> "Входящие"
                    else -> "Профиль"
                }

                val item = LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    setPadding(dp(if (isSel) 12 else 6), dp(6), dp(if (isSel) 12 else 6), dp(6))
                    background = if (isSel) {
                        GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = dp(22).toFloat()
                            setColor(MeowTheme.pillBg)
                        }
                    } else null
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        dp(44),
                        if (isSel) 1.75f else 1.0f
                    )
                    setOnClickListener {
                        selectedIdx = i
                        lastThemeSig = ""
                        boundTabs.getOrNull(i)?.performClick()
                        rebuild(activity)
                    }
                    if (role == 3) {
                        // Long-press on Profile tab opens MeowTok Settings (1-to-1 with iOS!)
                        setOnLongClickListener {
                            MeowSettingsDialog.show(activity)
                            true
                        }
                    }
                }

                val iconSz = dp(24)
                val iv = ImageView(activity).apply {
                    if (role == 3 && !isSel) {
                        val cat = MeowAssets.roundedCatIcon(activity, dp(28), dp(14).toFloat())
                        if (cat != null) setImageBitmap(cat)
                        else setImageBitmap(MeowTabIcons.tabIcon(role, false, iconSz))
                    } else {
                        setImageBitmap(MeowTabIcons.tabIcon(role, isSel, iconSz))
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        if (role == 3 && !isSel) dp(28) else iconSz,
                        if (role == 3 && !isSel) dp(28) else iconSz
                    )
                }
                item.addView(iv)

                if (isSel) {
                    item.addView(TextView(activity).apply {
                        text = label
                        setTextColor(MeowTheme.pillFg)
                        textSize = 13.5f
                        maxLines = 1
                        typeface = MeowTheme.displayFont(activity, bold = true)
                        setPadding(dp(6), 0, 0, 0)
                    })
                }

                row.addView(item)
            }

            frame.addView(row)
            addView(frame)
            card = frame
            MeowLogger.log("FloatingTabBar synced (tabs=$count, sel=$selectedIdx, style=${MeowTheme.style})")
        }
    }
}
