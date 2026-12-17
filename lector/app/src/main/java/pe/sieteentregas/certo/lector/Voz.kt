package pe.sieteentregas.certo.lector

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Voz del lector (desde la v12). El propio lector dice cada Yape apenas lo lee, aunque la pantalla
 * esté apagada o la app cerrada: antes la voz dependía de que la caja estuviera abierta en pantalla.
 * La caja y el Mostrador no repiten lo que la voz acaba de decir (ver reciente()).
 */
object Voz {
    private var tts: TextToSpeech? = null
    private var lista = false
    private var pendiente: String? = null
    @Volatile private var dichoEn = 0L
    private val main = Handler(Looper.getMainLooper())

    /** true si el lector acaba de anunciar un pago: la caja y el Mostrador no lo repiten. */
    fun reciente() = System.currentTimeMillis() - dichoEn < 8000

    fun frase(monto: Double, nombre: String, prueba: Boolean): String {
        if (prueba) return "Esto es una prueba. No es un pago real."
        val soles = monto.toLong()
        val cent = Math.round((monto - soles) * 100)
        val dicho = "$soles " + (if (soles == 1L) "sol" else "soles") + if (cent > 0) " con $cent" else ""
        return "Recibiste $dicho de " + nombre.replace("*", "").trim()
    }

    fun decir(c: Context, texto: String) {
        dichoEn = System.currentTimeMillis()
        val app = c.applicationContext
        main.post {
            // El teléfono puede estar bloqueado: se mantiene despierto lo que dura la frase.
            try {
                (app.getSystemService(Context.POWER_SERVICE) as PowerManager)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "certo:voz").acquire(15000)
            } catch (_: Exception) {}
            if (lista) hablar(texto) else { pendiente = texto; iniciar(app) }
        }
    }

    private fun iniciar(app: Context) {
        if (tts != null) return
        tts = TextToSpeech(app) { st ->
            main.post {
                if (st == TextToSpeech.SUCCESS) {
                    lista = true
                    tts?.language = Locale("es", "PE")
                    tts?.setAudioAttributes(AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    pendiente?.let { hablar(it) }
                } else {
                    // Sin motor de voz: se reintenta con el próximo pago.
                    try { tts?.shutdown() } catch (_: Exception) {}
                    tts = null
                }
                pendiente = null
            }
        }
    }

    private fun hablar(texto: String) {
        try { tts?.speak(texto, TextToSpeech.QUEUE_ADD, Bundle(), "pago-" + System.nanoTime()) } catch (_: Exception) {}
    }
}
