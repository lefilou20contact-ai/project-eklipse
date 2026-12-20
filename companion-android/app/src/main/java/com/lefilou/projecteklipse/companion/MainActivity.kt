package com.lefilou.projecteklipse.companion

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.net.URL
import kotlin.concurrent.thread

/**
 * Compagnon Android PROJECT: EKLIPSE (squelette fonctionnel).
 *
 * Le joueur saisit l'IP du PC Minecraft et le code d'appairage affiché
 * en jeu (/eklipse compagnons oui). L'appli interroge le serveur
 * d'événements du mod en réseau local (docs/PROTOCOLE-COMPAGNONS.md)
 * et réagit : plein écran noir, message, vibrations sur screamer.
 *
 * À construire avec Android Studio / Gradle Android (non inclus ici :
 * ce squelette est prêt à coller dans un projet Android vide,
 * minSdk 26, permission INTERNET + VIBRATE).
 */
class MainActivity : Activity() {
    private var since = 0L
    private var running = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
        val ipField = EditText(this).apply { hint = "IP du PC (ex. 192.168.1.42)" }
        val codeField = EditText(this).apply { hint = "Code d'appairage (6 chiffres)" }
        val message = TextView(this).apply {
            text = "Il sait que tu es là."
            textSize = 22f
            setTextColor(Color.rgb(232, 217, 138))
            gravity = Gravity.CENTER
        }
        val button = Button(this).apply {
            text = "S'appairer"
            setOnClickListener {
                if (!running) {
                    running = true
                    pollLoop(ipField.text.toString().trim(), codeField.text.toString().trim(), message)
                }
            }
        }
        layout.addView(title); layout.addView(ipField); layout.addView(codeField)
        layout.addView(button); layout.addView(message)
        setContentView(layout)
    }

    private fun pollLoop(host: String, code: String, message: TextView) {
        thread {
            while (running) {
                try {
                    val body = URL("http://$host:8765/events?code=$code&since=$since")
                        .readText()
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
                                    if (type == "screamer") Color.WHITE
                                    else Color.rgb(232, 217, 138))
                            }
                            if (type == "screamer") vibrate(longArrayOf(0, 300, 100, 300, 100, 600))
                            else if (type == "message") vibrate(longArrayOf(0, 200))
                        }
                    }
                } catch (e: Exception) {
                    Thread.sleep(3000)
                }
                Thread.sleep(700)
            }
        }
    }

    private fun vibrate(pattern: LongArray) {
        val vibrator = getSystemService(Vibrator::class.java)
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
    }
}
