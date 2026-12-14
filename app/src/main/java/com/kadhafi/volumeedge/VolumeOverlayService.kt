package com.kadhafi.volumeedge

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import kotlin.math.abs

/**
 * Foreground service that renders the volume shortcut over other apps,
 * adapts its position on orientation changes, and opens the system volume panel on tap.
 */
class VolumeOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: PrefsManager
    private var overlayView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var activeStyle: String? = null

    override fun onCreate() {
        super.onCreate()
        prefs = PrefsManager(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        startAsForeground()
        createOverlayView()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                prefs.isServiceEnabled = false
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE_APPEARANCE -> {
                if (activeStyle != prefs.buttonStyle) {
                    removeOverlayView()
                    createOverlayView()
                } else {
                    updateOverlayAppearance()
                }
            }
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val view = overlayView ?: return
        val params = layoutParams ?: return
        applyPositionFromPercent(params)
        if (view.isAttachedToWindow) {
            windowManager.updateViewLayout(view, params)
        }
    }

    override fun onDestroy() {
        removeOverlayView()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun removeOverlayView() {
        overlayView?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }
        overlayView = null
        layoutParams = null
        activeStyle = null
    }

    private fun startAsForeground() {
        val channelId = CHANNEL_ID
        val notificationManager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            channelId,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        notificationManager.createNotificationChannel(channel)

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, VolumeOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_volume_handle)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.action_stop), stopIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createOverlayView() {
        val style = prefs.buttonStyle
        val layoutRes = when (style) {
            PrefsManager.STYLE_FLOATING_BUBBLE -> R.layout.overlay_bubble
            PrefsManager.STYLE_EDGE_TAB -> R.layout.overlay_edge_tab
            else -> R.layout.overlay_handle
        }

        val view = LayoutInflater.from(this).inflate(layoutRes, null)
        val density = resources.displayMetrics.density
        val (widthPx, heightPx) = resolveDimensionsPx(style, density)

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        applyGravity(params, style)
        applyPositionFromPercent(params)

        // Larger tap slop so slightly shaky taps on the edge still trigger reliably.
        val tapSlop = maxOf(ViewConfiguration.get(this).scaledTouchSlop, (12 * density).toInt())
        val isFreeDrag = (style == PrefsManager.STYLE_FLOATING_BUBBLE)

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false

        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - initialTouchX
                    val dy = event.rawY - initialTouchY
                    if (!isDragging && (abs(dx) > tapSlop || abs(dy) > tapSlop)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val (screenW, screenH) = getScreenSize()
                        val maxX = (screenW - params.width).coerceAtLeast(0)
                        val maxY = (screenH - params.height).coerceAtLeast(0)
                        if (isFreeDrag) {
                            params.x = (initialX + dx.toInt()).coerceIn(0, maxX)
                        }
                        params.y = (initialY + dy.toInt()).coerceIn(0, maxY)
                        windowManager.updateViewLayout(v, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (isDragging) {
                        val (screenW, screenH) = getScreenSize()
                        val maxX = (screenW - params.width).coerceAtLeast(1)
                        val maxY = (screenH - params.height).coerceAtLeast(1)
                        if (isFreeDrag) {
                            prefs.xPercent = params.x.toFloat() / maxX.toFloat()
                        }
                        prefs.yPercent = params.y.toFloat() / maxY.toFloat()
                    } else {
                        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        openSystemVolumePanel()
                    }
                    true
                }
                else -> false
            }
        }

        overlayView = view
        layoutParams = params
        activeStyle = style
        applyAppearanceToView(view)
        windowManager.addView(view, params)
    }

    private fun updateOverlayAppearance() {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val style = prefs.buttonStyle
        val density = resources.displayMetrics.density
        val (widthPx, heightPx) = resolveDimensionsPx(style, density)

        params.width = widthPx
        params.height = heightPx
        applyGravity(params, style)
        applyPositionFromPercent(params)

        applyAppearanceToView(view)
        if (view.isAttachedToWindow) {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun resolveDimensionsPx(style: String, density: Float): Pair<Int, Int> {
        return when (style) {
            PrefsManager.STYLE_FLOATING_BUBBLE -> {
                val size = (52 * density).toInt()
                size to size
            }
            PrefsManager.STYLE_EDGE_TAB -> {
                (40 * density).toInt() to (68 * density).toInt()
            }
            else -> {
                (32 * density).toInt() to (prefs.handleHeightDp * density).toInt()
            }
        }
    }

    private fun applyGravity(params: WindowManager.LayoutParams, style: String) {
        params.gravity = if (style == PrefsManager.STYLE_FLOATING_BUBBLE) {
            Gravity.TOP or Gravity.START
        } else {
            Gravity.TOP or (if (prefs.isRightSide) Gravity.END else Gravity.START)
        }
    }

    private fun applyPositionFromPercent(params: WindowManager.LayoutParams) {
        val (screenW, screenH) = getScreenSize()
        val maxX = (screenW - params.width).coerceAtLeast(0)
        val maxY = (screenH - params.height).coerceAtLeast(0)
        params.x = if (prefs.buttonStyle == PrefsManager.STYLE_FLOATING_BUBBLE) {
            (prefs.xPercent * maxX).toInt().coerceIn(0, maxX)
        } else {
            0
        }
        params.y = (prefs.yPercent * maxY).toInt().coerceIn(0, maxY)
    }

    private fun getScreenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = resources.displayMetrics
            metrics.widthPixels to metrics.heightPixels
        }
    }

    private fun applyAppearanceToView(view: View) {
        val handleBar = view.findViewById<View>(R.id.handleBar)
        handleBar.alpha = prefs.handleAlphaPercent / 100f
    }

    private fun openSystemVolumePanel() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_SAME,
            AudioManager.FLAG_SHOW_UI
        )
    }

    companion object {
        const val ACTION_STOP = "com.kadhafi.volumeedge.ACTION_STOP"
        const val ACTION_UPDATE_APPEARANCE = "com.kadhafi.volumeedge.ACTION_UPDATE_APPEARANCE"
        private const val CHANNEL_ID = "volume_edge_service_channel"
        private const val NOTIFICATION_ID = 1001
    }
}
