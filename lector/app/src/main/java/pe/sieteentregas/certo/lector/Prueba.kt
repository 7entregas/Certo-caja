package pe.sieteentregas.certo.lector

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import kotlin.random.Random

/** Notificación de prueba: recorre el mismo camino que un Yape real, marcada como prueba. */
object Prueba {
    /** false si falta el permiso para mostrar avisos (hay que pedirlo desde una pantalla). */
    fun enviar(c: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("prueba", "Pruebas de Certo", NotificationManager.IMPORTANCE_DEFAULT))
        val montos = listOf("3.50", "12.50", "20", "35", "45.80")
        val nombres = listOf("Maria Lop*", "Juan Men*", "Rosa Qui*")
        val txt = if (Random.nextBoolean())
            "${nombres.random()} te envió un pago por S/ ${montos.random()}. El cód. de seguridad es: ${Random.nextInt(100, 999)}"
        else
            "Yape! ANA ROJAS VARGAS te envió un pago por S/ ${montos.random()}"
        val n = Notification.Builder(c, "prueba")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Prueba de Certo")
            .setContentText(txt)
            .setStyle(Notification.BigTextStyle().bigText(txt))
            .addExtras(Bundle().apply { putBoolean("certo_prueba", true) })
            .setAutoCancel(true)
            .build()
        nm.notify(Random.nextInt(1000, 99999), n)
        return true
    }
}
