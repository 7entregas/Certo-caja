package pe.sieteentregas.certo.lector

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

/** Servicio con aviso fijo "Certo está protegiendo tus pagos". Con él, Android trata al lector como app importante y no lo cierra tan fácil. */
class Guardia : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Store.loggedIn(this)) { stopSelf(); return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CANAL, "Certo activo", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Aviso fijo mientras Certo lee tus pagos"
            setShowBadge(false)
        })
        val abrir = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val negocio = Store.str(this, "negNombre") ?: "tu negocio"
        val n = Notification.Builder(this, CANAL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Certo está protegiendo tus pagos")
            .setContentText("Leyendo los Yapes de $negocio")
            .setOngoing(true)
            .setContentIntent(abrir)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(ID, n)
        } catch (_: Exception) {}
        Despertador.programar(this)
        Trabajo.enFondo(this, forzar = false)
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        Despertador.programar(this)
    }

    companion object {
        const val CANAL = "guardia"
        const val ID = 4401

        fun iniciar(c: Context) {
            if (!Store.loggedIn(c)) return
            try {
                val i = Intent(c, Guardia::class.java)
                if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
            } catch (_: Exception) {
                Despertador.programar(c)
            }
        }

        fun detener(c: Context) {
            try { c.stopService(Intent(c, Guardia::class.java)) } catch (_: Exception) {}
            Despertador.cancelar(c)
        }
    }
}
