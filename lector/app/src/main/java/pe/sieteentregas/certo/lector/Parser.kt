package pe.sieteentregas.certo.lector

/** Lee el texto de una notificación de Yape. Formato A: Yape a Yape (nombre con *, código). Formato B: desde Plin u otra billetera ("Yape! ...", nombre completo, sin código). */
object Parser {
    data class Pago(val monto: Double, val nombre: String, val codigo: String?, val formato: String)

    private val rePago = Regex("""(.+?)\s+te\s+envi[oó]\s+un\s+pago\s+por\s+S/\.?\s*([\d.,]+)""", RegexOption.IGNORE_CASE)
    private val reCodigo = Regex("""c[oó]d(?:igo|\.)?\s*de\s+seguridad\s+es:?\s*(\d{3})""", RegexOption.IGNORE_CASE)

    fun monto(s: String): Double? {
        var x = s.trim().trimEnd('.', ',')
        x = when {
            Regex("""^\d{1,3}(,\d{3})+(\.\d{1,2})?$""").matches(x) -> x.replace(",", "")
            Regex("""^\d+,\d{1,2}$""").matches(x) -> x.replace(",", ".")
            Regex("""^\d{1,3}(\.\d{3})+(,\d{1,2})?$""").matches(x) -> x.replace(".", "").replace(",", ".")
            else -> x.replace(",", "")
        }
        return x.toDoubleOrNull()?.takeIf { it > 0 }
    }

    fun parse(texto: String): Pago? {
        val t = texto.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        val m = rePago.find(t) ?: return null
        var nombre = m.groupValues[1].trim()
        val esB = nombre.startsWith("Yape!", ignoreCase = true)
        nombre = nombre.replace(Regex("^.*?Yape!\\s*", RegexOption.IGNORE_CASE), "").trim()
        nombre = nombre.substringAfterLast(". ").trim()
        val monto = monto(m.groupValues[2]) ?: return null
        val codigo = reCodigo.find(t)?.groupValues?.get(1)
        val formato = if (codigo != null && !esB) "A" else "B"
        if (nombre.isEmpty()) return null
        return Pago(monto, nombre, codigo, formato)
    }
}
