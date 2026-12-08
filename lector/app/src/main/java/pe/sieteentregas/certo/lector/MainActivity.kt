package pe.sieteentregas.certo.lector

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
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
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.random.Random

/** Pantalla del lector: ingreso, permisos, estado y prueba. Colores de Certo (azul noche). */
class MainActivity : Activity() {
    private val bg = Color.parseColor("#13233A")
    private val card = Color.parseColor("#192D49")
    private val ink = Color.parseColor("#EEF2F8")
    private val soft = Color.parseColor("#A3B6D2")
    private val ok = Color.parseColor("#5CCB8A")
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
        mostrar()
    }

    override fun onResume() { super.onResume(); ui.post(refresco) }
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
        if (!Store.loggedIn(this)) ingreso() else panel()
    }

    private fun ingreso() {
        root.addView(texto("Ingresa con la misma cuenta del negocio que usas en la pantalla de caja.", 16f, soft, top = 18))
        val email = campo("Correo del negocio", false)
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
                ui.post {
                    b.isEnabled = true; b.text = "Ingresar"
                    if (r != null) err.text = r else mostrar()
                }
            }.start()
        }
        root.addView(b)
        root.addView(err)
    }

    private fun panel() {
        root.addView(texto(Store.str(this, "negNombre") ?: "", 22f, bold = true, top = 18))
        root.addView(texto(Store.str(this, "email") ?: "", 14f, soft))
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        estadoBox = box
        root.addView(box)
        pintarEstado()
        root.addView(boton("Dar permiso para leer notificaciones", false) { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) })
        root.addView(boton("Quitar el ahorro de batería para Certo", false) { quitarAhorro() })
        root.addView(boton("Enviar notificación de prueba", true) { prueba() })
        root.addView(texto("En Samsung, además: Ajustes → Batería → Límites de uso en segundo plano → Apps que nunca se suspenden → agrega Certo Lector.", 14f, soft, top = 18))
        root.addView(boton("Cerrar sesión", false) { Store.logout(this); mostrar() })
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
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            return
        }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("prueba", "Pruebas de Certo", NotificationManager.IMPORTANCE_DEFAULT))
        val montos = listOf("3.50", "12.50", "20", "35", "45.80")
        val nombres = listOf("Maria Lop*", "Juan Men*", "Rosa Qui*")
        val txt = if (Random.nextBoolean())
            "${nombres.random()} te envió un pago por S/ ${montos.random()}. El cód. de seguridad es: ${Random.nextInt(100, 999)}"
        else
            "Yape! ANA ROJAS VARGAS te envió un pago por S/ ${montos.random()}"
        val n = Notification.Builder(this, "prueba")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Prueba de Certo")
            .setContentText(txt)
            .setStyle(Notification.BigTextStyle().bigText(txt))
            .addExtras(Bundle().apply { putBoolean("certo_prueba", true) })
            .setAutoCancel(true)
            .build()
        nm.notify(Random.nextInt(1000, 99999), n)
    }
}
