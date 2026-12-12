package pe.sieteentregas.certo.lector

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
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

/** Modo mostrador: pantalla de pagos encima del bloqueo, prendida mientras carga. Muestra cada pago en grande y lo dice con voz. */
class Mostrador : Activity(), TextToSpeech.OnInitListener {
    private val bg = Color.parseColor("#13233A")
    private val bgPago = Color.parseColor("#1C3A5E")
    private val ink = Color.parseColor("#EEF2F8")
    private val soft = Color.parseColor("#A3B6D2")
    private val pay = Color.parseColor("#5CCB8A")
    private val amb = Color.parseColor("#F2B33D")
    private val bad = Color.parseColor("#FF7B7B")
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var raiz: LinearLayout
    private lateinit var etiqueta: TextView
    private lateinit var grande: TextView
    private lateinit var detalle: TextView
    private lateinit var estado: TextView
    private var tts: TextToSpeech? = null
    private var ttsOk = false
    private var visto: String? = null

    private val tic = object : Runnable {
        override fun run() { pintar(); ui.postDelayed(this, 1000) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(26), dp(30), dp(26), dp(30))
        }
        val arriba = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        estado = texto("", 14f, soft).apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        val ajustes = texto("Ajustes", 14f, soft).apply { setPadding(dp(12), dp(10), 0, dp(10)); setOnClickListener { abrirAjustes() } }
        arriba.addView(estado); arriba.addView(ajustes)
        etiqueta = texto("", 19f, soft)
        grande = texto("", 96f, ink, bold = true).apply { setSingleLine(); layoutParams = LinearLayout.LayoutParams(-1, -2); setAutoSizeTextTypeUniformWithConfiguration(40, 140, 2, TypedValue.COMPLEX_UNIT_SP) }
        detalle = texto("", 22f, ink)
        val centro = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
            addView(etiqueta); addView(grande); addView(detalle)
        }
        raiz.addView(arriba); raiz.addView(centro)
        setContentView(raiz)
        visto = Store.str(this, "uHuella")
        tts = TextToSpeech(this, this)
        Store.setStr(this, "modo", "mostrador")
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

        val lat = Store.long(this, "latido")
        val seg = if (lat > 0) (System.currentTimeMillis() - lat) / 1000 else -1L
        estado.text = when {
            seg in 0..90 -> "Conectado" + if (cargando()) "" else ". Conecta el cargador para que la pantalla no se apague"
            seg < 0 -> "Esperando la primera señal"
            else -> "Sin señal hace $seg s"
        }
        estado.setTextColor(if (seg in 0..90) soft else if (seg < 0) amb else bad)

        val h = Store.str(this, "uHuella")
        val en = Store.long(this, "uEn")
        val nuevo = h != null && h != visto
        if (nuevo) { visto = h; anunciar() }
        val reciente = h != null && System.currentTimeMillis() - en < 20000
        if (reciente) {
            val prueba = Store.bool(this, "uPrueba")
            raiz.setBackgroundColor(bgPago)
            etiqueta.text = if (prueba) "Prueba a las ${Store.hora(en)}. No es un pago real" else "Pago recibido a las ${Store.hora(en)}"
            etiqueta.setTextColor(if (prueba) amb else pay)
            grande.text = "S/ " + String.format(Locale.US, "%.2f", Store.float(this, "uMonto"))
            grande.alpha = if (prueba) 0.55f else 1f
            val cod = Store.str(this, "uCodigo")
            detalle.text = (Store.str(this, "uNombre") ?: "") + if (cod != null) "\nCódigo $cod" else ""
        } else {
            raiz.setBackgroundColor(bg)
            etiqueta.text = Store.str(this, "negNombre") ?: ""
            etiqueta.setTextColor(soft)
            grande.text = Store.hora(System.currentTimeMillis())
            grande.alpha = 1f
            detalle.text = if (h != null) "Último pago: S/ " + String.format(Locale.US, "%.2f", Store.float(this, "uMonto")) + ", " + Store.hora(en) else "Esperando pagos"
        }
    }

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
