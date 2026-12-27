package com.lefilou.projecteklipse.companion

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Compagnon Android PROJECT: EKLIPSE.
 *
 * Le joueur saisit l'IP du PC Minecraft et le code d'appairage affiché
 * en jeu (/eklipse consentement oui, puis /eklipse compagnons oui).
 * L'appli interroge le serveur d'événements du mod en réseau local
 * (docs/PROTOCOLE-COMPAGNONS.md) et réagit : plein écran, flash et
 * vibrations sur appel caisse, affichage des phases d'éclipse.
 * Écran gardé allumé pendant la session, IP/code mémorisés,
 * bouton d'arrêt. Aucune donnée ne quitte le réseau local.
 */
class MainActivity : Activity() {
    @Volatile private var since = 0L
    @Volatile private var running = false
    @Volatile private var generation = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val prefs = getSharedPreferences("eklipse", Context.MODE_PRIVATE)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(12, 10, 4))
            setPadding(48, 48, 48, 48)
        }
        val title = TextView(this).apply {
            text = "PROJECT: EKLIPSE"
            textSize = 28f
            setTextColor(Color.rgb(232, 217, 138))
            gravity = Gravity.CENTER
        }
        val ipField = EditText(this).apply {
            hint = "IP du PC (ex. 192.168.1.42)"
            setText(prefs.getString("ip", ""))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val codeField = EditText(this).apply {
            hint = "Code d'appairage (6 chiffres)"
            setText(prefs.getString("code", ""))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val message = TextView(this).apply {
            text = "Il sait que tu es là."
            textSize = 24f
            setTextColor(Color.rgb(232, 217, 138))
            gravity = Gravity.CENTER
        }
        val status = TextView(this).apply {
            text = "En attente d'appairage."
            textSize = 14f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
        }
        val button = Button(this).apply { text = "S'appairer" }
        button.setOnClickListener {
            if (running) {
                running = false
                generation++
                button.text = "S'appairer"
                status.text = "Arrêté. Les autres écrans se taisent."
            } else {
                val ip = ipField.text.toString().trim()
                val code = codeField.text.toString().trim()
                if (!ip.matches(Regex("[A-Za-z0-9.-]+")) || !code.matches(Regex("\\d{6}"))) {
                    status.text = "IP du PC et code à 6 chiffres requis."
                    return@setOnClickListener
                }
                prefs.edit().putString("ip", ip).putString("code", code).apply()
                running = true
                // Ne pas rejouer les anciens événements à l'appairage.
                since = Long.MAX_VALUE
                val gen = ++generation
                button.text = "Arrêter"
                status.text = "Connecté. Écran gardé allumé."
                pollLoop(gen, ip, code, layout, message, status)
            }
        }
        layout.addView(title); layout.addView(ipField); layout.addView(codeField)
        layout.addView(button); layout.addView(message); layout.addView(status)
        setContentView(layout)
    }

    override fun onDestroy() {
        running = false
        generation++
        super.onDestroy()
    }

    private fun pollLoop(
        gen: Int, host: String, code: String,
        layout: LinearLayout, message: TextView, status: TextView
    ) {
        thread {
            while (running && gen == generation) {
                try {
                    val conn = URL("http://$host:8765/events?code=$code&since=$since")
                        .openConnection() as HttpURLConnection
                    conn.connectTimeout = 3000
                    conn.readTimeout = 3000
                    if (conn.responseCode == 403) {
                        runOnUiThread {
                            status.text = "Code invalide. Vérifie le code affiché en jeu."
                        }
                        conn.disconnect()
                        Thread.sleep(3000)
                        continue
                    }
                    val body = try {
                        conn.inputStream.bufferedReader().readText()
                    } finally {
                        conn.disconnect()
                    }
                    val json = JSONObject(body)
                    since = json.optLong("last", since)
                    val events = json.optJSONArray("events")
                    if (events != null) {
                        for (i in 0 until events.length()) {
                            val event = events.getJSONObject(i)
                            val type = event.optString("type")
                            val text = event.optString("message")
                            runOnUiThread {
                                message.text = if (type == "screamer") "🐧 $text" else text
                                message.setTextColor(
                                    when (type) {
                                        "screamer" -> Color.WHITE
                                        "phase" -> Color.rgb(191, 217, 232)
                                        else -> Color.rgb(232, 217, 138)
                                    }
                                )
                                if (type == "phase") status.text = "Phase : $text"
                            }
                            when (type) {
                                "screamer" -> {
                                    vibrate(longArrayOf(0, 300, 100, 300, 100, 600))
                                    flash(layout)
                                }
                                "message" -> vibrate(longArrayOf(0, 200))
                                "vibrate" -> vibrate(longArrayOf(0, 120, 80, 120, 80, 300))
                                "glitch" -> {
                                    vibrate(longArrayOf(0, 90, 60, 90, 60, 240))
                                    flash(layout)
                                }
                                "flash" -> {
                                    vibrate(longArrayOf(0, 200, 80, 200))
                                    flash(layout)
                                }
                                "phase" -> vibrate(longArrayOf(0, 80, 60, 80))
                                "context" -> {
                                    // Vibration d'abord, message ensuite.
                                    vibrate(longArrayOf(0, 200))
                                    Thread.sleep(300)
                                    runOnUiThread { message.text = text }
                                }
                                "delayed" -> {
                                    // Message différé : joué même jeu fermé,
                                    // tant que l'app reste ouverte.
                                    thread {
                                        Thread.sleep(45000)
                                        runOnUiThread { message.text = text }
                                        vibrate(longArrayOf(0, 200, 80, 200))
                                    }
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        if (running) status.text = "Connexion perdue, nouvel essai…"
                    }
                    Thread.sleep(3000)
                }
                Thread.sleep(700)
            }
        }
    }

    /** Flash glitch bref sur appel caisse, comme sur les écrans PC. */
    private fun flash(layout: LinearLayout) {
        thread {
            repeat(3) {
                runOnUiThread { layout.setBackgroundColor(Color.WHITE) }
                Thread.sleep(180)
                runOnUiThread { layout.setBackgroundColor(Color.BLACK) }
                Thread.sleep(180)
            }
            runOnUiThread { layout.setBackgroundColor(Color.rgb(12, 10, 4)) }
        }
    }

    private fun vibrate(pattern: LongArray) {
        val vibrator = getSystemService(Vibrator::class.java)
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
    }
}
