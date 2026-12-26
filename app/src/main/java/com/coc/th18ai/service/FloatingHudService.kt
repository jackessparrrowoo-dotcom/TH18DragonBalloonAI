package com.coc.th18ai.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.coc.th18ai.MainActivity
import com.coc.th18ai.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest

/**
 * Draggable Floating Companion Dashboard HUD (Foreground Service).
 * Provides Start Analysis, Stop, Pause, Resume, and Strategy / Army / Hero / Spell quick views.
 * Manual play companion ONLY — zero screen injection or automated taps.
 */
class FloatingHudService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: View? = null
    private var params: WindowManager.LayoutParams? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var expanded = true

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        setupOverlay()
        OverlayStateController.setOverlayRunning(true)
    }

    private fun setupOverlay() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 180
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 18, 24, 18)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EE0E0B22"))
                cornerRadius = 28f
                setStroke(3, Color.parseColor("#8B5CF6"))
            }
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "⚡ TH18 AI HUD"
            setTextColor(Color.parseColor("#FBBF24"))
            textSize = 13f
            setPadding(0, 0, 20, 0)
        }
        val statusBadge = TextView(this).apply {
            text = "IDLE"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 11f
            setPadding(0, 0, 16, 0)
        }
        val toggleBtn = Button(this).apply {
            text = "—"
            setTextColor(Color.WHITE)
            textSize = 12f
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(8, 0, 8, 0)
        }
        headerRow.addView(title)
        headerRow.addView(statusBadge)
        headerRow.addView(toggleBtn)
        container.addView(headerRow)

        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val contentText = TextView(this).apply {
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 11f
            setPadding(0, 10, 0, 12)
            maxWidth = 560
        }

        // Action buttons row
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun makeActionBtn(label: String, bgHex: String, onClick: () -> Unit): Button =
            Button(this).apply {
                text = label
                textSize = 10f
                setTextColor(Color.WHITE)
                setPadding(12, 4, 12, 4)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(bgHex))
                    cornerRadius = 14f
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, 72
                ).apply { marginEnd = 8 }
                setOnClickListener { onClick() }
            }

        controls.addView(makeActionBtn("Start", "#7C3AED") {
            OverlayStateController.setRunState(HudRunState.ANALYZING)
        })
        controls.addView(makeActionBtn("Pause", "#0284C7") {
            OverlayStateController.setRunState(HudRunState.PAUSED)
        })
        controls.addView(makeActionBtn("Resume", "#059669") {
            OverlayStateController.setRunState(HudRunState.ANALYZING)
        })
        controls.addView(makeActionBtn("Stop", "#B91C1C") {
            OverlayStateController.setRunState(HudRunState.IDLE)
            stopSelf()
        })

        // Tabs row
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 10, 0, 0)
        }
        HudTab.entries.forEach { tab ->
            tabs.addView(
                makeActionBtn(tab.label, "#1E1B4B") {
                    OverlayStateController.setTab(tab)
                }
            )
        }

        body.addView(contentText)
        body.addView(controls)
        body.addView(tabs)
        container.addView(body)

        toggleBtn.setOnClickListener {
            expanded = !expanded
            body.visibility = if (expanded) View.VISIBLE else View.GONE
            toggleBtn.text = if (expanded) "—" else "+"
        }

        // Smooth drag listener on header
        headerRow.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f
            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                val p = params ?: return false
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = p.x; startY = p.y
                        touchX = event.rawX; touchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        p.x = startX + (event.rawX - touchX).toInt()
                        p.y = startY + (event.rawY - touchY).toInt()
                        windowManager?.updateViewLayout(container, p)
                        return true
                    }
                }
                return false
            }
        })

        rootView = container
        windowManager?.addView(container, params)

        serviceScope.launch {
            OverlayStateController.state.collectLatest { snap ->
                statusBadge.text = snap.runState.name
                contentText.text = when (snap.activeTab) {
                    HudTab.STRATEGY -> "🎯 ${snap.strategySummary}"
                    HudTab.ARMY -> "🎈 ${snap.armySummary}"
                    HudTab.HEROES -> "👑 ${snap.heroSummary}"
                    HudTab.SPELLS -> "✨ ${snap.spellSummary}"
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        rootView?.let { runCatching { windowManager?.removeView(it) } }
        rootView = null
        OverlayStateController.setOverlayRunning(false)
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.hud_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.hud_notification_title))
            .setContentText(getString(R.string.hud_notification_text))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "th18_hud_channel"
        private const val NOTIFICATION_ID = 1801

        fun start(context: Context) {
            val intent = Intent(context, FloatingHudService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingHudService::class.java))
        }
    }
}
