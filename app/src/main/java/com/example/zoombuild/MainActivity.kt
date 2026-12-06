package com.example.zoombuild

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {

    companion object {
        const val PREFS = "zoom_prefs"
        const val KEY_TRAVEL = "travel_pct"
        const val KEY_DURATION = "duration_ms"
        const val KEY_INVERT = "invert"
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
        }

        fun label(text: String, size: Float = 14f) = TextView(this).apply {
            this.text = text
            textSize = size
            setPadding(0, dp(12), 0, dp(4))
        }

        root.addView(label("ZoomBuild", 24f))
        root.addView(
            label(
                "Cara pakai:\n" +
                    "1. Tekan tombol di bawah, lalu aktifkan \"ZoomBuild\" di Aksesibilitas.\n" +
                    "2. Tombol + dan \u2212 akan muncul melayang di layar.\n" +
                    "3. Buka game, lalu tekan + untuk zoom in dan \u2212 untuk zoom out.\n" +
                    "Geser panel lewat ikon \u2630."
            )
        )

        root.addView(Button(this).apply {
            text = "Buka pengaturan Aksesibilitas"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })

        val travelLabel = label("")
        val travelBar = SeekBar(this).apply {
            max = 35
            progress = prefs.getInt(KEY_TRAVEL, 25) - 10
        }
        fun updateTravel() {
            travelLabel.text = "Jarak cubitan: ${travelBar.progress + 10}%"
        }
        updateTravel()
        travelBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                updateTravel()
                prefs.edit().putInt(KEY_TRAVEL, p + 10).apply()
            }

            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        root.addView(travelLabel)
        root.addView(travelBar)

        val durLabel = label("")
        val durBar = SeekBar(this).apply {
            max = 550
            progress = prefs.getInt(KEY_DURATION, 250) - 50
        }
        fun updateDur() {
            durLabel.text = "Durasi gestur: ${durBar.progress + 50} ms (makin kecil makin cepat)"
        }
        updateDur()
        durBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                updateDur()
                prefs.edit().putInt(KEY_DURATION, p + 50).apply()
            }

            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        root.addView(durLabel)
        root.addView(durBar)

        root.addView(CheckBox(this).apply {
            text = "Balik arah (kalau + malah zoom out di game)"
            isChecked = prefs.getBoolean(KEY_INVERT, false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(KEY_INVERT, checked).apply()
            }
        })

        setContentView(
            ScrollView(this).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                addView(root)
            }
        )
    }
}
