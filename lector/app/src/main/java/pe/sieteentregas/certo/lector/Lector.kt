package pe.sieteentregas.certo.lector

import android.app.Notification
import android.content.ComponentName
import android.os.Handler
import android.os.HandlerThread
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONObject
import java.security.MessageDigest

/** Escucha las notificaciones del teléfono; solo procesa las de Yape (y las de prueba de esta app). */
class Lector : NotificationListenerService() {
    private var hilo: HandlerThread? = null
    private var h: Handler? = null

    private val ciclo = object : Runnable {
        override fun run() {
            trabajar()
            h?.postDelayed(this, 30000)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        if (hilo == null) {
            hilo = HandlerThread("certo-lector").also { it.start() }
            h = Handler(hilo!!.looper)
        }
        h?.removeCallbacks(ciclo)
        h?.post(ciclo)
        Store.setLong(this, "conectado", System.currentTimeMillis())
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

    /** Solo el Yape oficial (Perú). Otras apps con "yape" en el nombre se ignoran. */
    private val YAPE_OFICIAL = setOf("com.bcp.innovacxion.yapeapp")

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        val ex = sbn.notification?.extras ?: return
        val prueba = pkg == packageName && ex.getBoolean("certo_prueba", false)
        if (!prueba && pkg !in YAPE_OFICIAL) return
        if (!Store.loggedIn(this)) return
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val big = ex.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""
        val candidatos = listOf(big, text, "$title $text", title).filter { it.isNotBlank() }
        var pago: Parser.Pago? = null
        var usado = ""
        for (cand in candidatos) { pago = Parser.parse(cand); if (pago != null) { usado = cand; break } }
        if (pago == null) {
            if (text.contains("S/") || big.contains("S/")) Store.setStr(this, "aviso", "Notificación de Yape no reconocida: " + (big.ifBlank { text }).take(120))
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
        Store.setStr(this, "ultimoPago", "S/ " + String.format("%.2f", pago.monto) + " de " + pago.nombre + ", " + Store.hora(sbn.postTime))
        h?.post { subirCola() } ?: Thread { subirCola() }.start()
    }

    private fun sha(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(24)

    @Synchronized
    private fun subirCola() {
        val q = Store.queue(this)
        for (i in 0 until q.length()) {
            val o = q.getJSONObject(i)
            val ok = try { Supa.subirPago(this, o) } catch (_: Exception) { false }
            if (ok) Store.dequeue(this, o.getString("huella")) else return
        }
    }

    private fun trabajar() {
        if (!Store.loggedIn(this)) return
        subirCola()
        val ahora = System.currentTimeMillis()
        val ok = try { Supa.latido(this) } catch (_: Exception) { false }
        if (ok) {
            val ultimo = Store.long(this, "latido")
            if (ultimo > 0 && ahora - ultimo > 150000) {
                try { Supa.eventoLector(this, ultimo, ahora) } catch (_: Exception) {}
            }
            Store.setLong(this, "latido", ahora)
            Store.setStr(this, "aviso", null)
        }
    }
}
