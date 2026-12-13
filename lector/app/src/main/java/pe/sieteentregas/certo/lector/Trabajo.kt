package pe.sieteentregas.certo.lector

import android.content.Context

/** El trabajo de fondo del lector: subir la cola de pagos y mandar la señal de vida. Lo usan el servicio, la alarma y la pantalla. */
object Trabajo {
    @Volatile private var ultimoIntento = 0L

    /** Manda la señal de vida y sube los pagos pendientes. Con forzar=false, no repite si se hizo hace menos de 20 s. */
    @Synchronized
    fun trabajar(c: Context, forzar: Boolean = true) {
        if (!Store.loggedIn(c)) return
        val ahora = System.currentTimeMillis()
        if (!forzar && ahora - ultimoIntento < 20000) return
        ultimoIntento = ahora
        subirCola(c)
        val ok = try { Supa.latido(c) } catch (_: Exception) { false }
        if (ok) {
            val ultimo = Store.long(c, "latido")
            if (ultimo > 0 && ahora - ultimo > 150000) {
                try { Supa.eventoLector(c, ultimo, ahora) } catch (_: Exception) {}
            }
            Store.setLong(c, "latido", ahora)
            if (Store.str(c, "aviso")?.startsWith("Notificación de Yape") != true) Store.setStr(c, "aviso", null)
        }
    }

    /** Lo mismo, en otro hilo (para no trabar la pantalla ni el lector). */
    fun enFondo(c: Context, forzar: Boolean = true) {
        val app = c.applicationContext
        Thread { try { trabajar(app, forzar) } catch (_: Exception) {} }.start()
    }

    @Synchronized
    fun subirCola(c: Context) {
        val q = Store.queue(c)
        for (i in 0 until q.length()) {
            val o = q.getJSONObject(i)
            val ok = try { Supa.subirPago(c, o) } catch (_: Exception) { false }
            if (ok) Store.dequeue(c, o.getString("huella")) else return
        }
        subirAvisos(c)
    }

    @Synchronized
    fun subirAvisos(c: Context) {
        val q = Store.avisos(c)
        for (i in 0 until q.length()) {
            val o = q.getJSONObject(i)
            val ok = try { Supa.eventoNoLeido(c, o) } catch (_: Exception) { false }
            if (ok) Store.quitarAviso(c, o.getString("clave")) else return
        }
    }
}
