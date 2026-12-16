package pe.sieteentregas.certo.lector

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Datos guardados en el teléfono: sesión, negocio, cola de pagos por subir y estado. */
object Store {
    private fun p(c: Context) = c.getSharedPreferences("certo", Context.MODE_PRIVATE)

    fun str(c: Context, k: String): String? = p(c).getString(k, null)
    fun setStr(c: Context, k: String, v: String?) = p(c).edit().putString(k, v).apply()
    fun long(c: Context, k: String): Long = p(c).getLong(k, 0L)
    fun setLong(c: Context, k: String, v: Long) = p(c).edit().putLong(k, v).apply()

    /** Hay sesión del negocio (puede faltar elegir si es lector o solo pantalla). */
    fun sesion(c: Context) = str(c, "refresh") != null && str(c, "negId") != null

    /** Sesión lista: ya se eligió si este celular es lector o solo pantalla. */
    fun loggedIn(c: Context) = sesion(c) && str(c, "rol") != null

    /** Este celular lee los Yapes y tiene su llave (desde la v8). */
    fun esLector(c: Context) = loggedIn(c) && str(c, "rol") == "lector" && str(c, "llave") != null

    /** El dueño quitó este lector desde la caja: deja de leer hasta volver a ingresar. */
    fun lectorQuitado(c: Context) = loggedIn(c) && str(c, "rol") == "lector" && str(c, "llave") == null

    fun logout(c: Context) = p(c).edit().clear().apply()

    /**
     * Identificador propio de este celular (desde la v10). Vive en otro archivo para que no se borre
     * al cerrar sesión: así el mismo celular recupera su lugar de lector al volver a ingresar.
     */
    fun dispositivo(c: Context): String {
        val e = c.getSharedPreferences("certo_equipo", Context.MODE_PRIVATE)
        e.getString("id", null)?.let { return it }
        val id = java.util.UUID.randomUUID().toString()
        e.edit().putString("id", id).apply()
        return id
    }

    /** Último pago leído, para la pantalla del modo mostrador. */
    fun guardarUltimo(c: Context, huella: String, monto: Double, nombre: String, codigo: String?, en: Long, prueba: Boolean, formato: String = "A") {
        p(c).edit().putString("uFormato", formato)
            .putString("uHuella", huella).putFloat("uMonto", monto.toFloat()).putString("uNombre", nombre)
            .putString("uCodigo", codigo).putLong("uEn", en).putBoolean("uPrueba", prueba).apply()
    }
    fun bool(c: Context, k: String): Boolean = p(c).getBoolean(k, false)
    fun float(c: Context, k: String): Float = p(c).getFloat(k, 0f)

    @Synchronized
    fun queue(c: Context): JSONArray = JSONArray(str(c, "queue") ?: "[]")

    @Synchronized
    fun enqueue(c: Context, o: JSONObject) {
        val q = queue(c)
        for (i in 0 until q.length()) if (q.getJSONObject(i).optString("huella") == o.optString("huella")) return
        q.put(o)
        setStr(c, "queue", q.toString())
    }

    @Synchronized
    fun dequeue(c: Context, huella: String) {
        val q = queue(c)
        val n = JSONArray()
        for (i in 0 until q.length()) if (q.getJSONObject(i).optString("huella") != huella) n.put(q.getJSONObject(i))
        setStr(c, "queue", n.toString())
    }

    /** Avisos de Yape que no se pudieron leer, por subir como evento "no_leido". Máx. 50. */
    @Synchronized
    fun avisos(c: Context): JSONArray = JSONArray(str(c, "avisos") ?: "[]")

    @Synchronized
    fun agregarAviso(c: Context, o: JSONObject) {
        val q = avisos(c)
        for (i in 0 until q.length()) if (q.getJSONObject(i).optString("clave") == o.optString("clave")) return
        val n = JSONArray()
        for (i in maxOf(0, q.length() - 49) until q.length()) n.put(q.getJSONObject(i))
        n.put(o)
        setStr(c, "avisos", n.toString())
        setLong(c, "noLeidos", long(c, "noLeidos") + 1)
    }

    @Synchronized
    fun quitarAviso(c: Context, clave: String) {
        val q = avisos(c)
        val n = JSONArray()
        for (i in 0 until q.length()) if (q.getJSONObject(i).optString("clave") != clave) n.put(q.getJSONObject(i))
        setStr(c, "avisos", n.toString())
    }

    fun iso(t: Long): String {
        val f = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        f.timeZone = TimeZone.getTimeZone("UTC")
        return f.format(Date(t))
    }

    fun hora(t: Long): String = SimpleDateFormat("HH:mm", Locale("es", "PE")).format(Date(t))
}
