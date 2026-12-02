package com.solin.crosshair

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {
    private fun send(a: String, v: Any? = null) {
        val i = Intent(this, OverlayService::class.java).setAction(a)
        when (v) { is Int -> i.putExtra("v", v); is Boolean -> i.putExtra("v", v) }
        startForegroundService(i)
    }

    private fun seek(label: String, max: Int, init: Int, root: LinearLayout, cb: (Int) -> Unit) {
        root.addView(TextView(this).apply { text = label })
        root.addView(SeekBar(this).apply {
            this.max = max; progress = init
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { if (u) cb(p) }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        })
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 48, 48, 48) }

        fun btn(t: String, f: () -> Unit) = root.addView(Button(this).apply { text = t; setOnClickListener { f() } })

        btn("Mulai crosshair") {
            if (!Settings.canDrawOverlays(this))
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            else send("START")
        }
        btn("Berhenti") { send("STOP") }
        var locked = false
        btn("Kunci / Buka posisi") { locked = !locked; send("LOCK", locked) }

        seek("Ukuran", 400, 120, root) { send("SIZE", maxOf(40, it)) }
        seek("Transparansi", 100, 100, root) { send("ALPHA", maxOf(10, it)) }

        val row = LinearLayout(this)
        listOf("Merah" to Color.RED, "Hijau" to Color.GREEN, "Putih" to Color.WHITE, "Kuning" to Color.YELLOW).forEach { (n, c) ->
            row.addView(Button(this).apply { text = n; setOnClickListener { send("COLOR", c) } })
        }
        root.addView(row)
        root.addView(TextView(this).apply {
            text = "Buka: seret crosshair untuk geser posisi. Kunci: sentuhan tembus ke aplikasi di bawahnya."
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }
}
