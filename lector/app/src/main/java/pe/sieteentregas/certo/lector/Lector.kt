package pe.sieteentregas.certo.lector

import android.app.Notification
import android.content.ComponentName
import android.os.Handler
import android.os.HandlerThread
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONObject
import java.security.MessageDigest

/** Escucha las notificaciones del teléfono; solo procesa las del Yape oficial (y las de prueba de esta app). */
class Lector : NotificationListenerService() {
    private var hilo: HandlerThread? = null
    private var h: Handler? = null

    /** Mientras el teléfono está despierto: señal cada 30 s. Dormido, la manda la alarma (Despertador). */
    private val ciclo = object : Runnable {
        override fun run() {
            Trabajo.trabajar(this@Lector, forzar = false)
            h?.postDelayed(this, 30000)
        }
    }

    /** Solo el Yape oficial (Perú). Otras apps con "yape" en el nombre se ignoran. */
    private val YAPE_OFICIAL = setOf("com.bcp.innovacxion.yapeapp")

    override fun onListenerConnected() {
        super.onListenerConnected()
        if (hilo == null) {
            hilo = HandlerThread("certo-lector").also { it.start() }
            h = Handler(hilo!!.looper)
        }
        h?.removeCallbacks(ciclo)
        h?.post(ciclo)
        Store.setLong(this, "conectado", System.currentTimeMillis())
        Guardia.iniciar(this)
        Despertador.programar(this)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        try { requestRebind(ComponentName(this, Lector::class.java)) } catch (_: Exception) {}
    }

    override fun onDestroy() {
        h?.removeCallbacksAndMessages(null)
        hilo?.quitSafely()
        hilo = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!Store.esLector(this)) return
        // Cualquier notificación despierta al teléfono: se aprovecha para la señal de vida.
        Trabajo.enFondo(this, forzar = false)
        val pkg = sbn.packageName ?: return
        val ex = sbn.notification?.extras ?: return
        val prueba = pkg == packageName && ex.getBoolean("certo_prueba", false)
        if (!prueba && pkg !in YAPE_OFICIAL) return
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val big = ex.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""
        val candidatos = listOf(big, text, "$title $text", title).filter { it.isNotBlank() }
        var pago: Parser.Pago? = null
        var usado = ""
        for (cand in candidatos) { pago = Parser.parse(cand); if (pago != null) { usado = cand; break } }
        if (pago == null) {
            if (text.contains("S/") || big.contains("S/")) {
                val txt = big.ifBlank { text }
                Store.setStr(this, "aviso", "Notificación de Yape no reconocida: " + txt.take(120))
                if (!prueba) {
                    // Se guarda en el celular y se sube como evento: la caja lo muestra para revisar y soporte lo ve.
                    Store.agregarAviso(this, JSONObject()
                        .put("clave", sha("$pkg|$txt|${sbn.postTime / 60000}"))
                        .put("desde", Store.iso(sbn.postTime))
                        .put("detalle", ((if (title.isNotBlank()) "$title: " else "") + txt).take(500)))
                    val app = applicationContext
                    Thread { try { Trabajo.subirAvisos(app) } catch (_: Exception) {} }.start()
                }
            }
            return
        }
        val base = "$pkg|${sbn.id}|${sbn.tag}|$usado|${sbn.postTime / 60000}"
        val huella = (if (prueba) "prueba-" else "yape-") + sha(base)
        val o = JSONObject()
            .put("negocio_id", Store.str(this, "negId"))
            .put("monto", pago.monto)
            .put("nombre", pago.nombre)
            .put("codigo", pago.codigo ?: JSONObject.NULL)
            .put("formato", pago.formato)
            .put("recibido_en", Store.iso(sbn.postTime))
            .put("huella", huella)
            .put("texto_original", usado)
        Store.enqueue(this, o)
        Store.setStr(this, "ultimoPago", (if (prueba) "Prueba: " else "") + "S/ " + String.format("%.2f", pago.monto) + " de " + pago.nombre + ", " + Store.hora(sbn.postTime))
        Store.guardarUltimo(this, huella, pago.monto, pago.nombre, pago.codigo, sbn.postTime, prueba, pago.formato)
        // La voz sale del propio lector, con la pantalla apagada o la app cerrada (v12).
        Voz.decir(this, Voz.frase(pago.monto, pago.nombre, prueba))
        val app = applicationContext
        Thread { try { Trabajo.subirCola(app) } catch (_: Exception) {} }.start()
    }

    private fun sha(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(24)
}
