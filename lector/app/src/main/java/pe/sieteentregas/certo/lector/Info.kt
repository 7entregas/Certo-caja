package pe.sieteentregas.certo.lector

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import org.json.JSONObject

/**
 * La "ficha" de este celular para el panel de soporte: versión de la app, modelo, permisos, batería.
 * Va con la señal de vida. Es un JSON abierto: soporte puede leer datos nuevos sin cambiar la base.
 * Nunca lleva nombres ni montos de quien paga.
 */
object Info {
    private const val CADA = 15 * 60 * 1000L

    fun armar(c: Context): JSONObject {
        val o = JSONObject()
        val pm = c.packageManager
        try {
            val pi = pm.getPackageInfo(c.packageName, 0)
            o.put("version", pi.versionName ?: "")
        } catch (_: Exception) {}
        o.put("modelo", (Build.MANUFACTURER + " " + Build.MODEL).trim())
        o.put("android", Build.VERSION.RELEASE)
        o.put("sdk", Build.VERSION.SDK_INT)
        o.put("modo", Store.str(c, "modo") ?: "bolsillo")
        o.put("permiso_lectura", permisoLectura(c))
        o.put("sin_ahorro_bateria", try {
            (c.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(c.packageName)
        } catch (_: Exception) { false })
        o.put("alarmas_exactas", try { Despertador.exactasOk(c) } catch (_: Exception) { false })
        o.put("notificaciones_app", try {
            (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled()
        } catch (_: Exception) { false })
        o.put("yape_instalado", try { pm.getPackageInfo("com.bcp.innovacxion.yapeapp", 0); true } catch (_: Exception) { false })
        o.put("cola", try { Store.queue(c).length() } catch (_: Exception) { 0 })
        o.put("avisos_cola", try { Store.avisos(c).length() } catch (_: Exception) { 0 })
        val uEn = Store.long(c, "uEn")
        if (uEn > 0) o.put("ultimo_leido", Store.iso(uEn))
        val con = Store.long(c, "conectado")
        if (con > 0) o.put("lector_conectado", Store.iso(con))
        o.put("no_leidos", Store.long(c, "noLeidos"))
        return o
    }

    /** Lo que se manda ahora: la ficha completa si cambió algo o pasaron 15 min; si no, nada (solo la hora). */
    fun paraEnviar(c: Context): JSONObject? {
        val o = armar(c)
        val firma = o.toString()
        val ahora = System.currentTimeMillis()
        if (firma == Store.str(c, "infoFirma") && ahora - Store.long(c, "infoEn") < CADA) return null
        bateria(c, o)
        return o
    }

    /** Anotar que la ficha llegó bien (para no repetirla en cada señal). */
    fun enviada(c: Context, o: JSONObject) {
        val copia = JSONObject(o.toString())
        copia.remove("bateria"); copia.remove("cargando")
        Store.setStr(c, "infoFirma", copia.toString())
        Store.setLong(c, "infoEn", System.currentTimeMillis())
    }

    private fun bateria(c: Context, o: JSONObject) {
        try {
            val i = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return
            val nivel = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val esc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (nivel >= 0 && esc > 0) o.put("bateria", nivel * 100 / esc)
            o.put("cargando", i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0)
        } catch (_: Exception) {}
    }

    private fun permisoLectura(c: Context): Boolean {
        val s = Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners") ?: return false
        return s.contains(ComponentName(c, Lector::class.java).flattenToString())
    }
}
