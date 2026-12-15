package pe.sieteentregas.certo.lector

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager

/** Alarma que despierta al teléfono un instante para mandar la señal de vida, aunque esté bloqueado. También arranca el lector al prender el teléfono. */
class Despertador : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        val app = c.applicationContext
        if (!Store.esLector(app)) return
        val fin = goAsync()
        val wl = (app.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "certo:latido")
        wl.acquire(25000)
        Thread {
            try {
                Guardia.iniciar(app)
                Trabajo.trabajar(app, forzar = true)
            } catch (_: Exception) {
            } finally {
                programar(app)
                try { if (wl.isHeld) wl.release() } catch (_: Exception) {}
                fin.finish()
            }
        }.start()
    }

    companion object {
        const val CADA_MS = 60000L

        private fun pi(c: Context): PendingIntent =
            PendingIntent.getBroadcast(
                c, 7, Intent(c, Despertador::class.java).setAction("pe.sieteentregas.certo.LATIDO"),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        /** true si Android deja usar alarmas exactas (permiso "Alarmas y recordatorios"). */
        fun exactasOk(c: Context): Boolean {
            if (Build.VERSION.SDK_INT < 31) return true
            return (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
        }

        fun programar(c: Context) {
            if (!Store.esLector(c)) return
            val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val cuando = System.currentTimeMillis() + CADA_MS
            try {
                if (exactasOk(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pi(c))
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pi(c))
            } catch (_: Exception) {
                try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pi(c)) } catch (_: Exception) {}
            }
        }

        fun cancelar(c: Context) {
            try { (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi(c)) } catch (_: Exception) {}
        }
    }
}
