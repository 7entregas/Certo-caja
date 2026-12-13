package pe.sieteentregas.certo.lector

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

/** Pantalla nativa de pagos (estilo ticket), encima del bloqueo. Se usa cuando la caja no carga por falta de internet: muestra y dice cada Yape igual, y vuelve sola a la caja cuando hay internet. */
class Mostrador : Activity(), TextToSpeech.OnInitListener {
    private val bg = Color.parseColor("#13233A")
    private val ranura = Color.parseColor("#0C1829")
    private val papel = Color.parseColor("#F1F3EE")
    private val tinta = Color.parseColor("#13233A")
    private val tintaSuave = Color.parseColor("#4A586B")
    private val ink = Color.parseColor("#EEF2F8")
    private val soft = Color.parseColor("#A3B6D2")
    private val amb = Color.parseColor("#F2B33D")
    private val ambPapel = Color.parseColor("#8A5A00")
    private val bad = Color.parseColor("#FF7B7B")
    private val condensada = Typeface.create("sans-serif-condensed", Typeface.BOLD)
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var reposo: LinearLayout
    private lateinit var reloj: TextView
    private lateinit var fecha: TextView
    private lateinit var ultimo: TextView
    private lateinit var pago: LinearLayout
    private lateinit var tkTag: TextView
    private lateinit var tkHora: TextView
    private lateinit var tkMonto: TextView
    private lateinit var tkNombre: TextView
    private lateinit var tkCodL: TextView
    private lateinit var tkCod: TextView
    private lateinit var estado: TextView
    private var tts: TextToSpeech? = null
    private var ttsOk = false
    private var visto: String? = null
    private var sinRed = false
    private var probado = 0L

    private val tic = object : Runnable {
        override fun run() { pintar(); ui.postDelayed(this, 1000) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sinRed = intent.getBooleanExtra("sinRed", false)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(22), dp(26), dp(22), dp(30))
        }
        val arriba = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        estado = texto("", 14f, soft).apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        val ajustes = texto(if (sinRed) "Abrir la caja" else "Ajustes", 14f, soft).apply {
            setPadding(dp(12), dp(10), 0, dp(10)); setOnClickListener { if (sinRed) volverACaja() else abrirAjustes() }
        }
        arriba.addView(estado); arriba.addView(ajustes)

        reloj = texto("", 120f, ink).apply { typeface = condensada; setSingleLine() }
        fecha = texto("", 19f, soft)
        val negocio = texto(Store.str(this, "negNombre") ?: "", 17f, soft)
        ultimo = texto("", 16f, soft).apply { setPadding(0, dp(18), 0, 0) }
        reposo = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(reloj); addView(fecha); addView(negocio); addView(ultimo) }

        // Ticket de papel que sale de la ranura, igual al de la caja.
        val slot = View(this).apply {
            background = GradientDrawable().apply { cornerRadius = dp(4).toFloat(); setColor(ranura) }
            layoutParams = LinearLayout.LayoutParams(-1, dp(7))
        }
        tkTag = texto("", 17f, tintaSuave).apply { typeface = condensada; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        tkHora = texto("", 17f, tintaSuave).apply { typeface = condensada }
        val cab = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; addView(tkTag); addView(tkHora) }
        tkMonto = texto("", 88f, tinta).apply {
            typeface = condensada; setSingleLine(); layoutParams = LinearLayout.LayoutParams(-1, -2)
            setAutoSizeTextTypeUniformWithConfiguration(44, 120, 2, TypedValue.COMPLEX_UNIT_SP)
        }
        tkNombre = texto("", 24f, tinta, bold = true)
        val linea = Punteada(this).apply { layoutParams = LinearLayout.LayoutParams(-1, dp(18)) }
        tkCodL = texto("", 15f, tintaSuave).apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        tkCod = texto("", 15f, tinta)
        val pie = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM; addView(tkCodL); addView(tkCod) }
        val tk = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(papel)
            setPadding(dp(18), dp(16), dp(18), dp(18))
            addView(cab); addView(tkMonto); addView(tkNombre); addView(linea); addView(pie)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { leftMargin = dp(8); rightMargin = dp(8) }
        }
        val dientes = Dientes(this, papel).apply { layoutParams = LinearLayout.LayoutParams(-1, dp(10)).apply { leftMargin = dp(8); rightMargin = dp(8) } }
        pago = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(slot); addView(tk); addView(dientes); visibility = View.GONE }

        val centro = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
        centro.addView(reposo, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL))
        centro.addView(pago, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL))
        raiz.addView(arriba); raiz.addView(centro)
        setContentView(raiz)
        visto = Store.str(this, "uHuella")
        tts = TextToSpeech(this, this)
    }

    /** Línea punteada del ticket. */
    private class Punteada(c: android.content.Context) : View(c) {
        private val p = Paint().apply { color = Color.parseColor("#B9C2CC"); strokeWidth = c.resources.displayMetrics.density * 2; pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f) }
        override fun onDraw(cv: Canvas) { cv.drawLine(0f, height / 2f, width.toFloat(), height / 2f, p) }
    }

    /** Borde dentado de abajo, como un ticket cortado. */
    private class Dientes(c: android.content.Context, color: Int) : View(c) {
        private val p = Paint().apply { this.color = color; isAntiAlias = true }
        override fun onDraw(cv: Canvas) {
            val w = height * 1.6f
            val path = Path()
            var x = 0f
            path.moveTo(0f, 0f)
            while (x < width) { path.lineTo(x + w / 2, height.toFloat()); path.lineTo(x + w, 0f); x += w }
            path.close()
            cv.drawPath(path, p)
        }
    }

    override fun onInit(status: Int) {
        ttsOk = status == TextToSpeech.SUCCESS
        if (ttsOk) tts?.language = Locale("es", "PE")
    }

    override fun onResume() {
        super.onResume()
        Guardia.iniciar(this)
        Trabajo.enFondo(this)
        ui.post(tic)
    }

    override fun onPause() { super.onPause(); ui.removeCallbacks(tic) }
    override fun onDestroy() { tts?.shutdown(); super.onDestroy() }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun texto(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
        setLineSpacing(0f, 1.1f)
    }

    private fun cargando(): Boolean {
        val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return false
        return i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
    }

    private fun pintar() {
        if (cargando()) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (sinRed && System.currentTimeMillis() - probado > 30000) { probado = System.currentTimeMillis(); if (hayInternet()) { volverACaja(); return } }

        val lat = Store.long(this, "latido")
        val seg = if (lat > 0) (System.currentTimeMillis() - lat) / 1000 else -1L
        estado.text = when {
            sinRed -> "Sin internet. Certo sigue leyendo tus Yapes"
            seg in 0..90 -> "Leyendo Yape" + if (cargando()) "" else ". Conecta el cargador para que la pantalla no se apague"
            seg < 0 -> "Esperando la primera señal"
            else -> "Sin señal hace $seg s"
        }
        estado.setTextColor(if (sinRed) amb else if (seg in 0..90) soft else if (seg < 0) amb else bad)

        val h = Store.str(this, "uHuella")
        val en = Store.long(this, "uEn")
        if (h != null && h != visto) { visto = h; anunciar() }
        val reciente = h != null && System.currentTimeMillis() - en < 20000
        val ahora = System.currentTimeMillis()
        if (reciente) {
            val prueba = Store.bool(this, "uPrueba")
            val plin = Store.str(this, "uFormato") == "B"
            tkTag.text = if (prueba) "Prueba. No es un pago real" else if (plin) "Recibido desde Plin" else "Yape recibido"
            tkTag.setTextColor(if (prueba) ambPapel else tintaSuave)
            tkHora.text = Store.hora(en)
            tkMonto.text = "S/ " + String.format(Locale.US, "%.2f", Store.float(this, "uMonto"))
            tkNombre.text = (Store.str(this, "uNombre") ?: "").replace("*", ".")
            val cod = Store.str(this, "uCodigo")
            if (cod != null) {
                tkCodL.text = "Código de seguridad"; tkCod.text = cod
                tkCod.typeface = condensada; tkCod.textSize = 40f; tkCod.letterSpacing = 0.06f
            } else {
                tkCodL.text = "Sin código"; tkCod.text = "Revisa el nombre completo"
                tkCod.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); tkCod.textSize = 15f; tkCod.letterSpacing = 0f
            }
            if (pago.visibility != View.VISIBLE) {
                pago.visibility = View.VISIBLE; reposo.visibility = View.GONE
                pago.translationY = -pago.height.toFloat().coerceAtLeast(dp(260).toFloat())
                pago.animate().translationY(0f).setDuration(900).setInterpolator(DecelerateInterpolator(2.5f)).start()
            }
        } else {
            pago.visibility = View.GONE; reposo.visibility = View.VISIBLE
            reloj.text = Store.hora(ahora)
            fecha.text = java.text.SimpleDateFormat("EEEE d 'de' MMMM", Locale("es", "PE")).format(java.util.Date(ahora))
            ultimo.text = if (h != null) "Último pago: S/ " + String.format(Locale.US, "%.2f", Store.float(this, "uMonto")) + ", " + Store.hora(en) else "Esperando pagos"
        }
    }

    private fun hayInternet(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return false
        val n = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return n.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun volverACaja() { startActivity(Intent(this, Caja::class.java)); finish() }

    private fun anunciar() {
        if (!ttsOk) return
        val prueba = Store.bool(this, "uPrueba")
        val m = Store.float(this, "uMonto").toDouble()
        val soles = m.toLong()
        val cent = Math.round((m - soles) * 100)
        val dicho = "$soles " + (if (soles == 1L) "sol" else "soles") + if (cent > 0) " con $cent" else ""
        val frase = if (prueba) "Esto es una prueba. No es un pago real."
                    else "Recibiste $dicho de " + (Store.str(this, "uNombre") ?: "").replace("*", "")
        tts?.speak(frase, TextToSpeech.QUEUE_FLUSH, null, "pago")
    }

    private fun abrirAjustes() {
        val ir = { startActivity(Intent(this, MainActivity::class.java).putExtra("ajustes", true)); finish() }
        val km = getSystemService(KeyguardManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && km.isKeyguardLocked) {
            km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() { ir() }
            })
        } else ir()
    }
}
