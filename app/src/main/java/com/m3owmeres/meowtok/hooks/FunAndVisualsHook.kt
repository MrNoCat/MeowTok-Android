package com.m3owmeres.meowtok.hooks

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Canvas
import android.graphics.Paint
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.m3owmeres.meowtok.core.MeowLogger
import com.m3owmeres.meowtok.core.MeowPrefs
import com.m3owmeres.meowtok.core.MeowReflect
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.callbacks.XC_LoadPackage
import kotlin.math.cos
import kotlin.math.sin

/**
 * Android counterparts of iOS Fun / Video / OLED / Links features:
 * - High Refresh Rate (ProMotion 90/120/144 Hz unlock)
 * - Anti-HDR (disables blinding HDR peak brightness)
 * - OLED Burn-In Guard (gentle periodic micro-shift of overlay container)
 * - Vehicle Motion Cues (accelerometer peripheral dots to prevent motion sickness)
 * - External Browser Links (opens external web URLs in system browser instead of TikTok WebView)
 */
object FunAndVisualsHook {
    private const val MOTION_CUES_TAG = "meowtok_motion_cues"
    private val main = Handler(Looper.getMainLooper())
    private var burnInTick = 0

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        // External Browser links hook (intercepts TikTok in-app CrossPlatform / Spark WebView launches)
        val actCls = Activity::class.java
        MeowReflect.hookAllSafe(actCls, "startActivity", object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (!MeowPrefs.externalBrowser) return
                val intent = param.args.firstOrNull { it is Intent } as? Intent ?: return
                val comp = intent.component?.className?.lowercase() ?: ""
                if (comp.contains("crossplatform") || comp.contains("spark") || comp.contains("bullet")) {
                    val url = intent.getStringExtra("url") ?: intent.dataString ?: return
                    if ((url.startsWith("http://") || url.startsWith("https://"))
                        && !url.contains("tiktok.com")
                        && !url.contains("tiktokv.com")
                        && !url.contains("byteoversea.com")
                    ) {
                        val ext = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        param.args[0] = ext
                    }
                }
            }
        })

        MeowLogger.log("FunAndVisualsHook installed")
    }

    fun applyToActivity(activity: Activity) {
        // 1. High Refresh Rate (ProMotion 90/120/144 Hz)
        if (MeowPrefs.highRefreshRate) {
            runCatching {
                val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    activity.display
                } else {
                    @Suppress("DEPRECATION")
                    activity.windowManager.defaultDisplay
                }
                val bestMode = display?.supportedModes?.maxByOrNull { it.refreshRate }
                if (bestMode != null && bestMode.refreshRate > 61f) {
                    val lp = activity.window.attributes
                    if (lp.preferredDisplayModeId != bestMode.modeId) {
                        lp.preferredDisplayModeId = bestMode.modeId
                        activity.window.attributes = lp
                    }
                }
            }
        }

        // 2. Anti-HDR
        if (MeowPrefs.antiHdr && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val lp = activity.window.attributes
                if (lp.colorMode != ActivityInfo.COLOR_MODE_DEFAULT) {
                    lp.colorMode = ActivityInfo.COLOR_MODE_DEFAULT
                    activity.window.attributes = lp
                }
            }
        }

        // 3. Vehicle Motion Cues overlay
        syncMotionCues(activity)

        // 4. OLED Burn-In micro-shift (subtle ±2px orbit on static overlays)
        if (MeowPrefs.oledBurnInGuard) {
            burnInTick = (burnInTick + 1) % 8
            val angle = burnInTick * (Math.PI / 4.0)
            val dx = (cos(angle) * 2.0).toFloat()
            val dy = (sin(angle) * 2.0).toFloat()
            val decor = activity.window?.decorView as? ViewGroup
            decor?.findViewWithTag<View>("meowtok_settings_pill")?.apply {
                translationX = dx
                translationY = dy
            }
        }
    }

    fun syncMotionCues(activity: Activity) {
        val decor = activity.window?.decorView as? ViewGroup ?: return
        val existing = decor.findViewWithTag<View>(MOTION_CUES_TAG)
        if (MeowPrefs.motionCues) {
            if (existing == null) {
                val v = MotionCuesOverlay(activity).apply {
                    tag = MOTION_CUES_TAG
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
                decor.addView(v)
            }
        } else if (existing != null) {
            decor.removeView(existing)
        }
    }

    /** Peripheral accelerometer dots (iOS 18 Vehicle Motion Cues / CLDMotionCues.x). */
    private class MotionCuesOverlay(context: Context) : View(context), SensorEventListener {
        private val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        private val accel = sm?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
            ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xAAFFFFFF.toInt()
            style = Paint.Style.FILL
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x55000000
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        private var offX = 0f
        private var offY = 0f

        init {
            isClickable = false
            isFocusable = false
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            if (accel != null) sm?.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI)
        }

        override fun onDetachedFromWindow() {
            sm?.unregisterListener(this)
            super.onDetachedFromWindow()
        }

        override fun onSensorChanged(event: SensorEvent) {
            val d = resources.displayMetrics.density
            val tx = (-event.values[0] * 7f * d).coerceIn(-22f * d, 22f * d)
            val ty = (event.values[1] * 7f * d).coerceIn(-22f * d, 22f * d)
            offX += (tx - offX) * 0.16f
            offY += (ty - offY) * 0.16f
            invalidate()
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0 || h <= 0) return
            val d = resources.displayMetrics.density
            val r = 4.2f * d
            val margin = 14f * d
            val ys = floatArrayOf(h * 0.28f, h * 0.50f, h * 0.72f)
            for (y in ys) {
                val lx = margin + offX
                val rx = w - margin + offX
                val cy = y + offY
                canvas.drawCircle(lx, cy, r, dotPaint)
                canvas.drawCircle(lx, cy, r, strokePaint)
                canvas.drawCircle(rx, cy, r, dotPaint)
                canvas.drawCircle(rx, cy, r, strokePaint)
            }
        }
    }
}
