package pe.sieteentregas.certo.lector

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Pantalla del lector: ingreso, "¿este celular recibe los Yapes?", permisos, estado y prueba. Colores de Certo (grafito). */
class MainActivity : Activity() {
    private val bg = Color.parseColor("#1B2125")
    private val card = Color.parseColor("#2B353B")
    private val ink = Color.parseColor("#F1F3EE")
    private val soft = Color.parseColor("#A3AFB5")
    private val ok = Color.parseColor("#4FD08C")
    private val amb = Color.parseColor("#F2B33D")
    private val bad = Color.parseColor("#FF7B7B")
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var root: LinearLayout
    private var estadoBox: LinearLayout? = null
    private val refresco = object : Runnable {
        override fun run() {
            if (Store.loggedIn(this@MainActivity)) pintarEstado()
            ui.postDelayed(this, 2000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val sv = ScrollView(this).apply { setBackgroundColor(bg); isFillViewport = true }
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(36), dp(22), dp(28)) }
        sv.addView(root)
        setContentView(sv)
        // Celular que venía de la v7 (sin llave): hay que volver a ingresar con la contraseña.
        if (Store.sesion(this) && Store.str(this, "rol") == null &&
            System.currentTimeMillis() - Store.long(this, "loginEn") > 8 * 60000) {
            Guardia.detener(this); Store.logout(this)
            Store.setStr(this, "avisoIngreso", "Certo se actualizó. Ingresa otra vez para activar este celular.")
        }
        mostrar()
        if (Store.loggedIn(this) && !intent.getBooleanExtra("ajustes", false)) {
            startActivity(Intent(this, Caja::class.java)); finish()
        }
    }

    override fun onResume() {
        super.onResume()
        ui.post(refresco)
        if (Store.esLector(this)) reparar()
    }

    /** Autorreparación: si el lector dejó de dar señal, lo vuelve a conectar y manda una señal ahora mismo. */
    private fun reparar() {
        Guardia.iniciar(this)
        Despertador.programar(this)
        Trabajo.enFondo(this)
        val lat = Store.long(this, "latido")
        if (permisoOk() && (lat == 0L || System.currentTimeMillis() - lat > 60000)) {
            val cn = ComponentName(this, Lector::class.java)
            try {
                packageManager.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
                packageManager.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
            } catch (_: Exception) {}
            try { NotificationListenerService.requestRebind(cn) } catch (_: Exception) {}
        }
    }
    override fun onPause() { super.onPause(); ui.removeCallbacks(refresco) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun texto(s: String, size: Float = 16f, color: Int = ink, bold: Boolean = false, top: Int = 0) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(top), 0, 0); setLineSpacing(0f, 1.15f)
    }

    private fun boton(s: String, primario: Boolean, onClick: () -> Unit) = Button(this).apply {
        text = s; isAllCaps = false; textSize = 16f
        setTextColor(if (primario) bg else ink)
        background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(if (primario) ink else card) }
        minHeight = dp(52)
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        setOnClickListener { onClick() }
    }

    private fun campo(hint: String, pass: Boolean) = EditText(this).apply {
        this.hint = hint; setHintTextColor(soft); setTextColor(ink); textSize = 17f
        inputType = if (pass) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                    else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(card) }
        setPadding(dp(14), dp(14), dp(14), dp(14))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
    }

    private fun mostrar() {
        root.removeAllViews()
        estadoBox = null
        root.addView(texto("Certo", 40f, bold = true))
        root.addView(texto("Lector de pagos", 18f, soft))
        when {
            !Store.sesion(this) -> ingreso()
            Store.str(this, "rol") == null -> pregunta()
            else -> panel()
        }
    }

    private fun ingreso() {
        Store.str(this, "avisoIngreso")?.let { root.addView(texto(it, 16f, amb, top = 18)); Store.setStr(this, "avisoIngreso", null) }
        root.addView(texto("Ingresa con la misma cuenta del negocio que usas en la pantalla de caja.", 16f, soft, top = 18))
        val email = campo("Correo registrado", false)
        val pass = campo("Contraseña", true)
        val err = texto("", 15f, bad, top = 8)
        root.addView(email)
        root.addView(pass)
        val b = boton("Ingresar", true) {}
        b.setOnClickListener {
            val e = email.text.toString().trim()
            val p = pass.text.toString()
            if (e.isEmpty() || p.isEmpty()) { err.text = "Escribe el correo y la contraseña."; return@setOnClickListener }
            b.isEnabled = false; b.text = "Ingresando…"
            Thread {
                val r = Supa.login(this, e, p)
                if (r == null) Supa.sesionCaja(this, e, p)
                ui.post {
                    b.isEnabled = true; b.text = "Ingresar"
                    if (r != null) err.text = r else mostrar()
                }
            }.start()
        }
        root.addView(b)
        root.addView(err)
        root.addView(texto("¿Aún no tienes cuenta?", 15f, soft, top = 26).apply { gravity = Gravity.CENTER })
        root.addView(boton("Regístrate", false) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Caja.BASE)))
        })
        root.addView(texto("Necesitas el código de invitación que te dio Certo.", 13f, soft, top = 6).apply { gravity = Gravity.CENTER })
    }

    /** Una sola vez después de ingresar: ¿este celular lee los Yapes o solo muestra la caja? */
    private fun pregunta() {
        root.addView(texto(Store.str(this, "negNombre") ?: "", 18f, soft, top = 4))
        root.addView(texto("¿Este celular recibe los Yapes del negocio?", 24f, bold = true, top = 26))
        root.addView(texto("Solo el celular donde llegan los Yapes debe leerlos. Los demás celulares solo muestran la caja.", 15f, soft, top = 8))
        val err = texto("", 15f, bad, top = 10)
        val si = boton("Sí, aquí llegan los Yapes", true) {}
        si.setOnClickListener {
            si.isEnabled = false; si.text = "Activando…"
            Thread {
                val r = Supa.registrarLector(this)
                ui.post {
                    si.isEnabled = true; si.text = "Sí, aquí llegan los Yapes"
                    if (r == null) { reparar(); startActivity(Intent(this, Caja::class.java)); finish() }
                    else {
                        err.text = r
                        if (r.contains("contraseña")) { Store.logout(this); Store.setStr(this, "avisoIngreso", r); mostrar() }
                    }
                }
            }.start()
        }
        root.addView(si)
        root.addView(texto("Este celular lee cada Yape, lo dice con voz y lo manda a las pantallas.", 14f, soft, top = 4))
        root.addView(boton("No, solo quiero ver la caja", false) {
            Store.setStr(this, "rol", "pantalla"); startActivity(Intent(this, Caja::class.java)); finish()
        })
        root.addView(texto("Para el celular de alguien que te ayuda o de un cajero. No lee Yapes.", 14f, soft, top = 4))
        root.addView(err)
    }

    private fun panel() {
        root.addView(boton("Volver a la caja", true) { startActivity(Intent(this, Caja::class.java)); finish() })
        root.addView(texto(Store.str(this, "negNombre") ?: "", 22f, bold = true, top = 18))
        root.addView(texto(Store.str(this, "email") ?: "", 14f, soft))
        if (!Store.esLector(this)) { panelPantalla(); return }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        estadoBox = box
        root.addView(box)
        pintarEstado()
        root.addView(texto("¿Dónde está este celular?", 18f, bold = true, top = 22))
        val modo = Store.str(this, "modo") ?: "bolsillo"
        root.addView(boton((if (modo == "mostrador") "✓ " else "") + "En el mostrador, cargando", modo == "mostrador") {
            Store.setStr(this, "modo", "mostrador"); mostrar()
        })
        root.addView(texto("La caja se ve encima del bloqueo y dice cada pago con voz. La pantalla queda prendida mientras carga.", 14f, soft, top = 4))
        root.addView(boton((if (modo != "mostrador") "✓ " else "") + "En el bolsillo", modo != "mostrador") {
            Store.setStr(this, "modo", "bolsillo"); mostrar()
        })
        root.addView(texto("Trabaja con la pantalla apagada. Verás el aviso fijo \"Certo está protegiendo tus pagos\".", 14f, soft, top = 4))
        root.addView(texto("Permisos", 18f, bold = true, top = 22))
        root.addView(boton("Dar permiso para leer notificaciones", false) { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) })
        if (Build.VERSION.SDK_INT >= 31 && !Despertador.exactasOk(this)) {
            root.addView(boton("Permitir alarmas y recordatorios", false) {
                try { startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))) } catch (_: Exception) {}
            })
        }
        root.addView(boton("Quitar el ahorro de batería para Certo", false) { quitarAhorro() })
        root.addView(boton("Enviar notificación de prueba", true) { prueba() })
        root.addView(texto("Si tu celular tiene \"Inicio automático\" o \"Apps que nunca se suspenden\", agrega ahí a Certo Lector. Así Android no lo apaga.", 14f, soft, top = 18))
        root.addView(boton("Cerrar sesión", false) { Guardia.detener(this); Store.logout(this); android.webkit.WebStorage.getInstance().deleteAllData(); mostrar() })
        val ver = try { packageManager.getPackageInfo(packageName, 0).versionName } catch (_: Exception) { "" }
        root.addView(texto("Versión $ver", 12f, soft, top = 18).apply { gravity = Gravity.CENTER })
    }

    /** Celular que solo muestra la caja, o lector que el dueño quitó desde la caja. */
    private fun panelPantalla() {
        val quitado = Store.lectorQuitado(this)
        root.addView(linea(if (quitado) bad else ok,
            if (quitado) "Este celular ya no lee los Yapes" else "Este celular solo muestra la caja",
            if (quitado) "Lo quitaron desde la caja (Menú, Lectores de Yape)." else "No lee Yapes. Los pagos los lee el celular donde llegan los Yapes."))
        root.addView(boton(if (quitado) "Volver a activar como lector" else "Usar este celular como lector", false) {
            Guardia.detener(this); Store.logout(this)
            Store.setStr(this, "avisoIngreso", "Ingresa con la contraseña del negocio y elige \"Sí, aquí llegan los Yapes\".")
            mostrar()
        })
        root.addView(boton("Cerrar sesión", false) { Guardia.detener(this); Store.logout(this); android.webkit.WebStorage.getInstance().deleteAllData(); mostrar() })
        val ver = try { packageManager.getPackageInfo(packageName, 0).versionName } catch (_: Exception) { "" }
        root.addView(texto("Versión $ver", 12f, soft, top = 18).apply { gravity = Gravity.CENTER })
    }

    private fun permisoOk(): Boolean {
        val s = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        return s.contains(ComponentName(this, Lector::class.java).flattenToString())
    }

    private fun bateriaOk(): Boolean =
        (getSystemService(POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(packageName)

    private fun linea(color: Int, t: String, sub: String): LinearLayout {
        val fila = LinearLayout(this)
        fila.orientation = LinearLayout.HORIZONTAL
        fila.gravity = Gravity.CENTER_VERTICAL
        fila.setPadding(0, dp(12), 0, dp(12))
        val punto = View(this)
        punto.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color) }
        punto.layoutParams = LinearLayout.LayoutParams(dp(12), dp(12)).apply { rightMargin = dp(12) }
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.addView(texto(t, 17f, bold = true))
        if (sub.isNotEmpty()) col.addView(texto(sub, 14f, soft))
        fila.addView(punto)
        fila.addView(col)
        return fila
    }

    private fun pintarEstado() {
        val box = estadoBox ?: return
        box.removeAllViews()
        val lat = Store.long(this, "latido")
        val seg = if (lat > 0) (System.currentTimeMillis() - lat) / 1000 else -1L
        val pOk = permisoOk()
        box.addView(linea(if (pOk) ok else bad,
            if (pOk) "Permiso concedido" else "Falta el permiso de notificaciones",
            if (pOk) "Certo puede leer las notificaciones de Yape." else "Toca el botón de abajo y activa Certo Lector."))
        val bOk = bateriaOk()
        box.addView(linea(if (bOk) ok else amb,
            if (bOk) "Sin ahorro de batería" else "Con ahorro de batería",
            if (bOk) "Android no debería cerrar el lector." else "Android podría cerrar el lector. Quítalo abajo."))
        if (Build.VERSION.SDK_INT >= 31) {
            val aOk = Despertador.exactasOk(this)
            box.addView(linea(if (aOk) ok else amb,
                if (aOk) "Alarmas permitidas" else "Faltan alarmas y recordatorios",
                if (aOk) "Certo da señal cada minuto aunque el teléfono esté bloqueado." else "Sin esto, la señal puede tardar con el teléfono bloqueado."))
        }
        val color = when { seg in 0..90 -> ok; seg < 0 -> amb; else -> bad }
        val titulo = when { seg in 0..90 -> "Conectado a Certo"; seg < 0 -> "Esperando la primera señal"; else -> "Sin señal" }
        box.addView(linea(color, titulo, if (seg >= 0) "Última señal hace $seg s" else "Aparece unos segundos después de dar el permiso."))
        val pend = Store.queue(this).length()
        if (pend > 0) box.addView(linea(amb, "$pend " + (if (pend == 1) "pago por subir" else "pagos por subir"), "Se suben solos al volver internet."))
        Store.str(this, "ultimoPago")?.let { box.addView(linea(ok, "Último pago leído", it)) }
        Store.str(this, "aviso")?.let { box.addView(linea(amb, "Aviso", it)) }
    }

    private fun quitarAhorro() {
        try {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun prueba() {
        if (!Prueba.enviar(this) && Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }
}
