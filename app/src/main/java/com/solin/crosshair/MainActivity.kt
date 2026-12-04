package com.solin.crosshair

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import java.io.File

class MainActivity : Activity() {
    private val bg = Color.parseColor("#0E0F13")
    private val cardColor = Color.parseColor("#171A21")
    private val line = Color.parseColor("#262A33")
    private val gold = Color.parseColor("#D4AF37")
    private val soft = Color.parseColor("#9AA0AB")
    private var alphaNow = 100

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun shape(fill: Int, r: Int, stroke: Int = 0) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(r).toFloat()
        if (stroke != 0) setStroke(dp(1), stroke)
    }

    private fun send(a: String, v: Any? = null) {
        val i = Intent(this, OverlayService::class.java).setAction(a)
        when (v) { is Int -> i.putExtra("v", v); is Boolean -> i.putExtra("v", v) }
        startForegroundService(i)
    }

    private fun refresh() {
        if (Settings.canDrawOverlays(this)) send("ALPHA", alphaNow)
    }

    private fun text(t: String, sp: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = t
        setTextColor(color)
        textSize = sp.toFloat()
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun card(root: LinearLayout, title: String): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(18))
            background = shape(cardColor, 20, line)
        }
        c.addView(text(title, 12, gold, true).apply { letterSpacing = 0.15f })
        root.addView(c, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        return c
    }

    private fun btn(parent: LinearLayout, t: String, filled: Boolean, f: () -> Unit): Button {
        val b = Button(this).apply {
            text = t
            isAllCaps = false
            textSize = 15f
            setTextColor(if (filled) Color.parseColor("#14161C") else gold)
            background = if (filled) shape(gold, 14) else shape(Color.TRANSPARENT, 14, gold)
            stateListAnimator = null
            setOnClickListener { f() }
        }
        parent.addView(b, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(10) })
        return b
    }

    private fun seek(parent: LinearLayout, name: String, max: Int, init: Int, cb: (Int) -> Unit) {
        parent.addView(text(name, 14, soft).apply { setPadding(0, dp(14), 0, 0) })
        parent.addView(SeekBar(this).apply {
            this.max = max
            progress = init
            progressTintList = ColorStateList.valueOf(gold)
            thumbTintList = ColorStateList.valueOf(gold)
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
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(28))
        }

        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(ImageView(this).apply { setImageResource(R.drawable.ic_logo) }, LinearLayout.LayoutParams(dp(60), dp(60)))
        val titles = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }
        titles.addView(text("CROSSHAIR", 22, gold, true).apply { letterSpacing = 0.2f })
        titles.addView(text("Panel Premium", 13, soft))
        head.addView(titles)
        root.addView(head)

        val c1 = card(root, "KONTROL")
        btn(c1, "Mulai crosshair", true) {
            if (!Settings.canDrawOverlays(this))
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            else send("START")
        }
        btn(c1, "Berhenti", false) { send("STOP") }
        var locked = false
        var lockBtn: Button? = null
        lockBtn = btn(c1, "Kunci posisi", false) {
            locked = !locked
            send("LOCK", locked)
            lockBtn?.text = if (locked) "Buka posisi" else "Kunci posisi"
        }

        val c2 = card(root, "TAMPILAN")
        seek(c2, "Ukuran", 400, 120) { send("SIZE", maxOf(40, it)) }
        seek(c2, "Transparansi", 100, 100) { alphaNow = maxOf(10, it); send("ALPHA", alphaNow) }
        c2.addView(text("Warna", 14, soft).apply { setPadding(0, dp(16), 0, dp(8)) })
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        listOf(Color.RED, Color.GREEN, Color.WHITE, Color.YELLOW, Color.CYAN).forEach { col ->
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    setShape(GradientDrawable.OVAL)
                    setColor(col)
                    setStroke(dp(2), line)
                }
                setOnClickListener { send("COLOR", col) }
            }
            row.addView(dot, LinearLayout.LayoutParams(dp(42), dp(42)).apply { rightMargin = dp(12) })
        }
        c2.addView(row)

        val c3 = card(root, "GAMBAR SENDIRI")
        btn(c3, "Pilih gambar crosshair", true) {
            val i = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*"; addCategory(Intent.CATEGORY_OPENABLE) }
            startActivityForResult(i, 77)
        }
        btn(c3, "Hapus gambar", false) {
            File(filesDir, "crosshair.png").delete()
            refresh()
        }
        c3.addView(text("Pakai PNG berlatar transparan. Warna hanya berlaku untuk crosshair bawaan.", 12, soft).apply {
            setPadding(0, dp(12), 0, 0)
        })

        root.addView(text("Seret crosshair untuk geser posisi. Saat dikunci, sentuhan tembus ke aplikasi di bawahnya.", 12, soft).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, 0)
        })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(bg)
            addView(root)
        })
    }
}
