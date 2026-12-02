package com.solin.crosshair

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import java.io.File

class MainActivity : Activity() {
    private var alphaNow = 100

    private fun send(a: String, v: Any? = null) {
        val i = Intent(this, OverlayService::class.java).setAction(a)
        when (v) { is Int -> i.putExtra("v", v); is Boolean -> i.putExtra("v", v) }
        startForegroundService(i)
    }

    private fun refresh() {
        if (Settings.canDrawOverlays(this)) send("ALPHA", alphaNow)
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

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 77 || res != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            var s = 1
            while (o.outWidth / s > 600 || o.outHeight / s > 600) s *= 2
            val o2 = BitmapFactory.Options().apply { inSampleSize = s }
            val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }
            if (bmp == null) {
                Toast.makeText(this, "Gambar tidak terbaca", Toast.LENGTH_SHORT).show()
                return
            }
            File(filesDir, "crosshair.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            Toast.makeText(this, "Gambar dipasang", Toast.LENGTH_SHORT).show()
            refresh()
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal memuat gambar", Toast.LENGTH_SHORT).show()
        }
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

        btn("Pilih gambar crosshair") {
            val i = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*"; addCategory(Intent.CATEGORY_OPENABLE) }
            startActivityForResult(i, 77)
        }
        btn("Hapus gambar (kembali ke bawaan)") {
            File(filesDir, "crosshair.png").delete()
            refresh()
        }

        seek("Ukuran", 400, 120, root) { send("SIZE", maxOf(40, it)) }
        seek("Transparansi", 100, 100, root) { alphaNow = maxOf(10, it); send("ALPHA", alphaNow) }

        val row = LinearLayout(this)
        listOf("Merah" to Color.RED, "Hijau" to Color.GREEN, "Putih" to Color.WHITE, "Kuning" to Color.YELLOW).forEach { (n, c) ->
            row.addView(Button(this).apply { text = n; setOnClickListener { send("COLOR", c) } })
        }
        root.addView(row)
        root.addView(TextView(this).apply {
            text = "Buka: seret crosshair untuk geser posisi. Kunci: sentuhan tembus ke aplikasi di bawahnya. Warna hanya berlaku untuk crosshair bawaan, gambar sendiri memakai warna aslinya."
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }
}
