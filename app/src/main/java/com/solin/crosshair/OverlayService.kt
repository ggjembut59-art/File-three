package com.solin.crosshair

import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.*

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var lp: WindowManager.LayoutParams
    private var view: CrosshairView? = null
    private var locked = false
    private var sx = 0f; private var sy = 0f; private var ox = 0; private var oy = 0

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        startForeground(1, notif())
        if (view == null) create()
        when (i?.action) {
            "SIZE" -> { val s = i.getIntExtra("v", 120); lp.width = s; lp.height = s; update() }
            "COLOR" -> { view?.color = i.getIntExtra("v", 0xFFFF0000.toInt()); view?.invalidate() }
            "ALPHA" -> { view?.alphaPct = i.getIntExtra("v", 100); view?.invalidate() }
            "LOCK" -> { locked = i.getBooleanExtra("v", false); applyLock() }
            "STOP" -> { stopSelf() }
        }
        return START_STICKY
    }

    private fun create() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        lp = WindowManager.LayoutParams(
            120, 120, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        view = CrosshairView(this).apply {
            setOnTouchListener { _, e ->
                if (locked) return@setOnTouchListener false
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = lp.x; oy = lp.y }
                    MotionEvent.ACTION_MOVE -> { lp.x = ox + (e.rawX - sx).toInt(); lp.y = oy + (e.rawY - sy).toInt(); update() }
                }
                true
            }
        }
        wm.addView(view, lp)
    }

    private fun applyLock() {
        lp.flags = if (locked) lp.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        else lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        update()
    }

    private fun update() { view?.let { wm.updateViewLayout(it, lp) } }

    private fun notif(): Notification {
        val ch = "overlay"
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(NotificationChannel(ch, "Overlay", NotificationManager.IMPORTANCE_LOW))
        return Notification.Builder(this, ch).setContentTitle("Crosshair aktif")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation).setOngoing(true).build()
    }

    override fun onDestroy() { view?.let { wm.removeView(it) }; view = null; super.onDestroy() }
}
