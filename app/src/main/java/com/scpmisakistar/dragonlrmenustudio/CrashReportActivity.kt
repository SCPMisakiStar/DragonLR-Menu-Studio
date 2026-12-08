package com.scpmisakistar.dragonlrmenustudio

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class CrashReportActivity : Activity() {
    private var report: String? = null
    private lateinit var openButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        report = CrashReportStore.read(application as StudioApplication)
        if (report.isNullOrBlank()) {
            openMainApp()
            return
        }
        showCrashReport(report!!)
    }

    private fun showCrashReport(text: String) {
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(14))
            setBackgroundColor(Color.rgb(16, 19, 26))
        }
        val heading = TextView(this).apply {
            this.text = "La aplicación se cerró"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
        }
        root.addView(heading, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val explanation = TextView(this).apply {
            this.text = "Se guardó el informe del cierre anterior. Cópialo antes de abrir la aplicación para evitar perderlo si vuelve a fallar."
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(8), 0, dp(12))
        }
        root.addView(explanation)
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.rgb(25, 31, 42))
            isFillViewport = true
        }
        val log = TextView(this).apply {
            this.text = text
            textSize = 11f
            typeface = android.graphics.Typeface.MONOSPACE
            setTextColor(Color.rgb(225, 232, 242))
            setTextIsSelectable(true)
            setPadding(dp(10), dp(10), dp(10), dp(10))
        }
        scroll.addView(log)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        val copyButton = Button(this).apply {
            this.text = "Copiar informe de crash"
            setOnClickListener {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("DragonLR Menu Studio crash report", text))
                openButton.isEnabled = true
                this.text = "Informe copiado"
                Toast.makeText(this@CrashReportActivity, "Informe copiado al portapapeles", Toast.LENGTH_LONG).show()
            }
        }
        root.addView(copyButton, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        })
        openButton = Button(this).apply {
            this.text = "Abrir aplicación"
            isEnabled = false
            setOnClickListener { openMainApp() }
        }
        root.addView(openButton, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(root)
    }

    private fun openMainApp() {
        CrashReportStore.clear(application as StudioApplication)
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
