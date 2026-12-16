package pe.sieteentregas.certo.lector

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Conexión con Supabase por REST (sin librerías externas). */
object Supa {
    const val URL_BASE = "https://tufpvltkahelkuqeavor.supabase.co"
    const val KEY = "sb_publishable_y9kmFjVGa6UG6anVB0RaIA_UHjAxtHp"

    data class Resp(val code: Int, val body: String)

    fun http(method: String, path: String, body: String?, token: String?, prefer: String? = null): Resp {
        val con = URL(URL_BASE + path).openConnection() as HttpURLConnection
        return try {
            con.requestMethod = method
            con.connectTimeout = 10000
            con.readTimeout = 10000
            con.setRequestProperty("apikey", KEY)
            con.setRequestProperty("Content-Type", "application/json")
            if (token != null) con.setRequestProperty("Authorization", "Bearer $token")
            if (prefer != null) con.setRequestProperty("Prefer", prefer)
            if (body != null) {
                con.doOutput = true
                con.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = con.responseCode
            val stream = if (code in 200..299) con.inputStream else con.errorStream
            Resp(code, stream?.bufferedReader()?.use { it.readText() } ?: "")
        } finally {
            con.disconnect()
        }
    }

    private fun guardarSesion(c: Context, j: JSONObject) {
        Store.setStr(c, "access", j.getString("access_token"))
        Store.setStr(c, "refresh", j.getString("refresh_token"))
        Store.setLong(c, "expires", System.currentTimeMillis() + j.optLong("expires_in", 3600) * 1000)
    }

    /** Devuelve null si todo salió bien, o un mensaje de error. */
    fun login(c: Context, email: String, pass: String): String? {
        val b = JSONObject().put("email", email).put("password", pass).toString()
        val r = try { http("POST", "/auth/v1/token?grant_type=password", b, null) } catch (e: Exception) { return "Sin conexión a internet. Intenta otra vez." }
        if (r.code != 200) return if (r.code == 400) "Correo o contraseña incorrectos." else "No se pudo ingresar (${r.code})."
        guardarSesion(c, JSONObject(r.body))
        val n = http("GET", "/rest/v1/negocios?select=id,nombre&limit=1", null, Store.str(c, "access"))
        val arr = org.json.JSONArray(n.body.ifBlank { "[]" })
        if (n.code != 200 || arr.length() == 0) { Store.logout(c); return "Esta cuenta no tiene un negocio asignado." }
        Store.setStr(c, "negId", arr.getJSONObject(0).getString("id"))
        Store.setStr(c, "negNombre", arr.getJSONObject(0).getString("nombre"))
        Store.setStr(c, "email", email)
        Store.setLong(c, "loginEn", System.currentTimeMillis())
        return null
    }

    /**
     * Sesión aparte para la caja web dentro de la app. No se comparte la del lector: si la caja
     * renovara el mismo token, el lector perdería su sesión. Se guarda hasta que la caja la tome.
     */
    fun sesionCaja(c: Context, email: String, pass: String) {
        try {
            val b = JSONObject().put("email", email).put("password", pass).toString()
            val r = http("POST", "/auth/v1/token?grant_type=password", b, null)
            if (r.code != 200) return
            val j = JSONObject(r.body)
            if (!j.has("expires_at")) j.put("expires_at", System.currentTimeMillis() / 1000 + j.optLong("expires_in", 3600))
            Store.setStr(c, "webSesion", j.toString())
        } catch (_: Exception) {}
    }

    /** Token vigente; lo renueva si está por vencer. */
    @Synchronized
    fun token(c: Context): String? {
        val refresh = Store.str(c, "refresh") ?: return null
        if (Store.long(c, "expires") - System.currentTimeMillis() > 120000) return Store.str(c, "access")
        val r = http("POST", "/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", refresh).toString(), null)
        if (r.code != 200) { Store.setStr(c, "aviso", "La sesión venció. Vuelve a ingresar."); return null }
        guardarSesion(c, JSONObject(r.body))
        return Store.str(c, "access")
    }

    /**
     * Registra este celular como lector (v8). La base solo entrega la llave si la contraseña se
     * escribió hace menos de 10 minutos. Devuelve null si salió bien, o un mensaje de error.
     */
    fun registrarLector(c: Context): String? {
        val t = token(c) ?: return "La sesión venció. Vuelve a ingresar."
        val modelo = (android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + android.os.Build.MODEL).trim()
        val r = try { http("POST", "/rest/v1/rpc/lector_registrar", JSONObject().put("modelo", modelo).put("dispositivo", Store.dispositivo(c)).toString(), t) }
                catch (e: Exception) { return "Sin conexión a internet. Intenta otra vez." }
        if (r.code !in 200..299) return mensaje(r.body) ?: "No se pudo activar el lector (${r.code})."
        val j = JSONObject(r.body)
        Store.setStr(c, "llave", j.getString("llave"))
        Store.setStr(c, "lectorId", j.getString("id"))
        Store.setStr(c, "rol", "lector")
        return null
    }

    private fun mensaje(body: String): String? = try { JSONObject(body).optString("message").ifBlank { null } } catch (_: Exception) { null }

    /** La base dijo que la llave ya no vale: el dueño quitó este lector desde la caja. */
    private fun revisarQuitado(c: Context, r: Resp): Boolean {
        if (r.code in 400..403 && r.body.contains("no autorizado")) {
            Store.setStr(c, "llave", null)
            Store.setStr(c, "aviso", "Este lector fue quitado desde la caja. Ingresa otra vez para volver a activarlo.")
            Guardia.detener(c)
            return true
        }
        return false
    }

    /** Sube un pago con la llave del lector. true si quedó guardado (o ya existía). */
    fun subirPago(c: Context, o: JSONObject): Boolean {
        val llave = Store.str(c, "llave") ?: return false
        val t = token(c) ?: return false
        val r = http("POST", "/rest/v1/rpc/lector_pago", JSONObject().put("llave", llave).put("pago", o).toString(), t)
        if (revisarQuitado(c, r)) return false
        return r.code in 200..299
    }

    /** Señal de vida del lector, con su llave (la hora la pone el servidor). */
    fun latido(c: Context): Boolean {
        val llave = Store.str(c, "llave") ?: return false
        val t = token(c) ?: return false
        val info = try { Info.paraEnviar(c) } catch (_: Exception) { null }
        val body = JSONObject().put("llave", llave)
        if (info != null) body.put("info", info)
        val r = http("POST", "/rest/v1/rpc/lector_senal", body.toString(), t)
        if (revisarQuitado(c, r)) return false
        val ok = r.code in 200..299
        if (ok && info != null) Info.enviada(c, info)
        return ok
    }

    /** Aviso de Yape que no se pudo leer: queda como evento para revisar en la caja y para soporte. */
    fun eventoNoLeido(c: Context, o: JSONObject): Boolean {
        val t = token(c) ?: return false
        val e = JSONObject().put("negocio_id", Store.str(c, "negId")).put("tipo", "no_leido")
            .put("desde", o.getString("desde")).put("hasta", o.getString("desde"))
            .put("detalle", o.getString("detalle"))
        return http("POST", "/rest/v1/eventos", e.toString(), t, "return=minimal").code == 201
    }

    fun eventoLector(c: Context, desde: Long, hasta: Long): Boolean {
        val t = token(c) ?: return false
        val o = JSONObject().put("negocio_id", Store.str(c, "negId")).put("tipo", "lector")
            .put("desde", Store.iso(desde)).put("hasta", Store.iso(hasta))
        return http("POST", "/rest/v1/eventos", o.toString(), t, "return=minimal").code == 201
    }
}
