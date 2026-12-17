package pe.sieteentregas.certo.lector

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.util.Locale

/**
 * Pantalla principal del lector: la misma caja web (Historial, Caja, Cierre) dentro de la app.
 * Lo que no depende de internet sigue siendo de la app: cada Yape leído se pasa a la caja al instante
 * (sin esperar a Supabase) y la voz la pone la app. Si la caja no carga (sin internet), se abre el
 * Mostrador nativo, que muestra y dice cada pago igual.
 */
class Caja : Activity(), TextToSpeech.OnInitListener {
    companion object {
        const val BASE = "https://certo.7entregas.pe/caja/"
        const val URL_CAJA = BASE + "?app=lector"
        const val CLAVE_SESION = "sb-tufpvltkahelkuqeavor-auth-token"
    }

    private val bg = Color.parseColor("#1B2125")
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var web: WebView
    private var tts: TextToSpeech? = null
    private var ttsOk = false
    private var visto: String? = null
    private var cargada = false
    private var fallo = false

    /** Cada medio segundo: ¿la app leyó un Yape nuevo? Se lo pasa a la caja. */
    private val tic = object : Runnable {
        override fun run() {
            pantallaPrendida()
            val h = Store.str(this@Caja, "uHuella")
            if (cargada && h != null && h != visto) { visto = h; pasarPago(h) }
            ui.postDelayed(this, 500)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Store.loggedIn(this)) { startActivity(Intent(this, MainActivity::class.java)); finish(); return }
        if (Store.str(this, "modo") == "mostrador") {
            if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
            else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.statusBarColor = bg
        window.navigationBarColor = bg
        web = WebView(this)
        web.setBackgroundColor(bg)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        web.addJavascriptInterface(Puente(), "CertoApp")
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
                val u = req.url
                if (u.host == "certo.7entregas.pe" || u.host == "7entregas.github.io") return false
                try { startActivity(Intent(Intent.ACTION_VIEW, u)) } catch (_: Exception) {}
                return true
            }
            override fun onPageFinished(view: WebView, url: String) {
                if (url.startsWith(BASE) && !fallo) cargada = true
            }
            override fun onReceivedError(view: WebView, req: WebResourceRequest, err: WebResourceError) {
                if (req.isForMainFrame) sinInternet()
            }
        }
        setContentView(web)
        visto = Store.str(this, "uHuella")
        tts = TextToSpeech(this, this)
        cargar()
    }

    /** Primera vez después de ingresar: la caja recibe su propia sesión (no comparte la del lector). */
    private fun cargar() {
        val ses = Store.str(this, "webSesion")
        if (ses != null) {
            Store.setStr(this, "webSesion", null)
            val js = "try{localStorage.setItem(" + JSONObject.quote(CLAVE_SESION) + "," + JSONObject.quote(ses) + ")}catch(e){}" +
                "location.replace(" + JSONObject.quote(URL_CAJA) + ")"
            web.loadDataWithBaseURL(BASE, "<!DOCTYPE html><html><body style=\"background:#1B2125\"><script>$js</script></body></html>", "text/html", "utf-8", null)
        } else web.loadUrl(URL_CAJA)
    }

    private fun sinInternet() {
        if (fallo) return
        if (!Store.esLector(this)) {
            // Solo pantalla: no hay lector aquí; se espera a que vuelva internet y se reintenta.
            web.loadDataWithBaseURL(BASE, "<!DOCTYPE html><html><body style=\"background:#1B2125;color:#F1F3EE;font:18px sans-serif;display:grid;place-items:center;height:90vh;text-align:center;padding:24px\"><p>Sin internet.<br><span style=\"color:#A3AFB5\">La caja vuelve sola cuando regrese la conexión.</span></p><script>setTimeout(function(){location.replace(" + JSONObject.quote(URL_CAJA) + ")},10000)</script></body></html>", "text/html", "utf-8", null)
            return
        }
        fallo = true
        startActivity(Intent(this, Mostrador::class.java).putExtra("sinRed", true))
        finish()
    }

    override fun onInit(status: Int) {
        ttsOk = status == TextToSpeech.SUCCESS
        if (ttsOk) tts?.language = Locale("es", "PE")
    }

    override fun onResume() {
        super.onResume()
        Guardia.iniciar(this)
        Despertador.programar(this)
        Trabajo.enFondo(this)
        web.onResume()
        ui.post(tic)
    }

    override fun onPause() { super.onPause(); ui.removeCallbacks(tic); web.onPause() }

    override fun onDestroy() { tts?.shutdown(); if (::web.isInitialized) web.destroy(); super.onDestroy() }

    @Deprecated("Atrás en Android")
    override fun onBackPressed() { moveTaskToBack(true) }

    /** Mostrador: pantalla prendida mientras carga. Bolsillo: se apaga como siempre. */
    private fun pantallaPrendida() {
        val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val carga = (i?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
        if (carga && Store.str(this, "modo") == "mostrador") window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    /** El Yape leído en este celular entra a la caja al instante, aunque no haya internet. */
    private fun pasarPago(huella: String) {
        val cod = Store.str(this, "uCodigo")
        val o = JSONObject()
            .put("huella", huella)
            .put("monto", Store.float(this, "uMonto").toDouble())
            .put("nombre", Store.str(this, "uNombre") ?: "")
            .put("codigo", cod ?: JSONObject.NULL)
            .put("formato", Store.str(this, "uFormato") ?: (if (cod != null) "A" else "B"))
            .put("en", Store.long(this, "uEn"))
            .put("prueba", Store.bool(this, "uPrueba"))
        web.evaluateJavascript("window.certoLocal&&certoLocal($o)", null)
    }

    private fun decir(x: String) {
        // El lector ya dijo este pago (Voz): la caja no lo repite.
        if (Store.esLector(this) && Voz.reciente()) return
        if (ttsOk) tts?.speak(x, TextToSpeech.QUEUE_FLUSH, null, "certo")
    }

    /** Lo que la caja web puede pedirle a la app. */
    inner class Puente {
        @JavascriptInterface fun decir(x: String) { ui.post { this@Caja.decir(x) } }
        @JavascriptInterface fun ajustes() { ui.post { startActivity(Intent(this@Caja, MainActivity::class.java).putExtra("ajustes", true)) } }
        @JavascriptInterface fun salir() {
            ui.post {
                Guardia.detener(this@Caja); Store.logout(this@Caja)
                startActivity(Intent(this@Caja, MainActivity::class.java)); finish()
            }
        }
        @JavascriptInterface fun prueba() { ui.post { if (!Prueba.enviar(this@Caja)) startActivity(Intent(this@Caja, MainActivity::class.java).putExtra("ajustes", true)) } }
        @JavascriptInterface fun rol(): String = if (Store.esLector(this@Caja)) "lector" else "pantalla"
        @JavascriptInterface fun lectorId(): String = Store.str(this@Caja, "lectorId") ?: ""
        @JavascriptInterface fun lugar(): String = Store.str(this@Caja, "modo") ?: "bolsillo"
        @JavascriptInterface fun version(): String =
            try { packageManager.getPackageInfo(packageName, 0).versionName ?: "" } catch (_: Exception) { "" }
        @JavascriptInterface fun abrir(url: String) { ui.post { try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) {} } }
    }
}
