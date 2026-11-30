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
import android.widget.Toast
import com.m3owmeres.meowtok.theme.MeowTabIcons
import com.m3owmeres.meowtok.theme.MeowTheme
import com.m3owmeres.meowtok.ui.attachMeowPressSpring

/**
 * 1-to-1 Android port of iOS MeowTok's dual "Яндекс Музыка" + "Spotify" pill bar (screenshot #4!)
 * injected directly onto TikTok's Music Detail (sound) screens.
 */
object MusicBarHook {
    private const val BAR_TAG = "meowtok_music_dual_bar"

    fun attachIfMusicScreen(activity: Activity) {
        val lo = activity.javaClass.name.lowercase()
        if (!lo.contains("music") && !lo.contains("sound") && !lo.contains("audio")) return
        val decor = activity.window?.decorView as? ViewGroup ?: return
        if (decor.findViewWithTag<View>(BAR_TAG) != null) return

        val dp = { v: Int -> MeowTheme.dp(activity, v) }
        val bar = LinearLayout(activity).apply {
            tag = BAR_TAG
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            elevation = dp(12).toFloat()
        }

        // Left pill: Yandex Music (dark warm amber glass + golden border + yellow circular note icon)
        val ymPill = makeMusicPill(
            activity = activity,
            title = "Яндекс Музыка",
            icon = MeowTabIcons.yandexIcon(dp(22)),
            bg = 0xEE2E260F.toInt(),
            stroke = 0x66FFCC00,
            onTap = {
                val query = scrapeTrackTitle(decor)
                Toast.makeText(activity, "Яндекс Музыка: ${query.ifEmpty { "настройка плейлиста" }}", Toast.LENGTH_SHORT).show()
                MusicSaveHook.openYandexSetup(activity)
            },
            onHold = { MusicSaveHook.openYandexSetup(activity) }
        )

        // Right pill: Spotify (dark emerald forest glass + #1DB954 border + green wave icon)
        val spPill = makeMusicPill(
            activity = activity,
            title = "Spotify",
            icon = MeowTabIcons.spotifyIcon(dp(22)),
            bg = 0xEE0F291A.toInt(),
            stroke = 0x661DB954,
            onTap = {
                val query = scrapeTrackTitle(decor)
                if (query.isNotEmpty()) {
                    MusicSaveHook.addTrackToSpotify(activity, query)
                } else {
                    MusicSaveHook.openSpotifySetup(activity)
                }
            },
            onHold = { MusicSaveHook.openSpotifySetup(activity) }
        )

        bar.addView(ymPill, LinearLayout.LayoutParams(0, dp(44), 1f).apply { rightMargin = dp(8) })
        bar.addView(spPill, LinearLayout.LayoutParams(0, dp(44), 1f))

        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply {
            leftMargin = dp(16)
            rightMargin = dp(16)
            bottomMargin = dp(84)
        }
        decor.addView(bar, lp)
    }

    private fun makeMusicPill(
        activity: Activity,
        title: String,
        icon: android.graphics.Bitmap,
        bg: Int,
        stroke: Int,
        onTap: () -> Unit,
        onHold: () -> Unit
    ): LinearLayout {
        val dp = { v: Int -> MeowTheme.dp(activity, v) }
        return LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(bg)
                setStroke(dp(1).coerceAtLeast(1), stroke)
            }
            setPadding(dp(10), dp(6), dp(10), dp(6))
            addView(ImageView(activity).apply {
                setImageBitmap(icon)
                layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply { rightMargin = dp(7) }
            })
            addView(TextView(activity).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 13.5f
                maxLines = 1
                typeface = MeowTheme.displayFont(activity, bold = true)
            })
            attachMeowPressSpring(onTap)
            setOnLongClickListener {
                onHold()
                true
            }
        }
    }

    /** Scrapes the visible track title from TikTok's MusicDetailActivity header. */
    private fun scrapeTrackTitle(root: ViewGroup): String {
        val q = ArrayDeque<View>()
        q.add(root)
        var checked = 0
        while (q.isNotEmpty() && checked < 180) {
            checked++
            val v = q.removeFirst()
            if (v.tag == BAR_TAG || v.visibility != View.VISIBLE) continue
            if (v is TextView) {
                val t = v.text?.toString()?.trim().orEmpty()
                if (t.length in 3..80
                    && !t.contains("публикац", ignoreCase = true)
                    && !t.contains("videos", ignoreCase = true)
                    && !t.contains("posts", ignoreCase = true)
                    && !t.equals("Сохранить", ignoreCase = true)
                    && !t.equals("Добавить в избранное", ignoreCase = true)
                    && !t.equals("Использовать звук", ignoreCase = true)
                ) {
                    return t
                }
            } else if (v is ViewGroup) {
                for (i in 0 until v.childCount) q.add(v.getChildAt(i))
            }
        }
        return ""
    }
}
