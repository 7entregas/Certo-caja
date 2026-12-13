package pe.sieteentregas.certo.lector

// Prueba automática de la lectura de avisos de Yape (Parser.kt).
// Los textos copian el formato real de Yape (capturas del 06/12/2026) con NOMBRES INVENTADOS:
// este repositorio es público y nunca lleva datos de clientes.
// Cómo correrla: ver tests/lector/correr.sh

private var fallas = 0
private var total = 0

private fun ok(caso: String, bien: Boolean, detalle: String = "") {
    total++
    if (bien) println("OK    $caso") else { fallas++; println("FALLA $caso $detalle") }
}

private fun pago(caso: String, texto: String, monto: Double, nombre: String, codigo: String?, formato: String) {
    val p = Parser.parse(texto)
    if (p == null) { ok(caso, false, "-> no se leyó"); return }
    val bien = p.monto == monto && p.nombre == nombre && p.codigo == codigo && p.formato == formato
    ok(caso, bien, "-> leyó $p")
}

private fun noEsPago(caso: String, texto: String) {
    val p = Parser.parse(texto)
    ok(caso, p == null, "-> lo tomó como pago: $p")
}

private fun monto(texto: String, esperado: Double?) {
    val m = Parser.monto(texto)
    ok("monto \"$texto\" = $esperado", m == esperado, "-> salió $m")
}

fun main() {
    println("== Formato A: de Yape a Yape (nombre recortado con *, código de seguridad) ==")
    pago("Yape a Yape, S/ 20 con código",
        "Juana Pér* te envió un pago por S/ 20. El cód. de seguridad es: 368",
        20.0, "Juana Pér*", "368", "A")
    pago("Yape a Yape, con decimales",
        "Rosa Qui* te envió un pago por S/ 12.50. El cód. de seguridad es: 041",
        12.5, "Rosa Qui*", "041", "A")
    pago("Yape a Yape, aviso en varias líneas",
        "Mario Lóp* te envió un pago por S/ 7\nEl cód. de seguridad es: 905",
        7.0, "Mario Lóp*", "905", "A")

    println("== Formato B: desde Plin u otra billetera (\"Yape!\", nombre completo, sin código) ==")
    pago("Plin a Yape, S/ 1.5",
        "Yape! CARLA ROJAS te envió un pago por S/ 1.5",
        1.5, "CARLA ROJAS", null, "B")
    pago("Plin a Yape, S/ 1 sin decimales, nombre largo",
        "Yape! Luis Alberto Flores Vega te envió un pago por S/ 1",
        1.0, "Luis Alberto Flores Vega", null, "B")
    pago("Plin a Yape, monto con miles",
        "Yape! PEDRO SALAS te envió un pago por S/ 1,250.50",
        1250.5, "PEDRO SALAS", null, "B")

    println("== Montos ==")
    monto("1,250.50", 1250.5)
    monto("25,5", 25.5)
    monto("1.000", 1000.0)
    monto("1.250,50", 1250.5)
    monto("1.5", 1.5)
    monto("20.", 20.0)
    monto("0.50", 0.5)
    monto("0", null)

    println("== No son pagos (no deben anunciarse) ==")
    noEsPago("publicidad de banco con S/",
        "Recibe hasta S/30,000 si vacían tu cuenta o realizan transferencias extrañas. Desde S/ 4.99")
    noEsPago("constancia de Plin enviada por ti",
        "Hola, te enviamos tu Constancia de Pago Plin. Código de operación 12345678")
    noEsPago("pago de S/ 0",
        "Yape! ANA TORRES te envió un pago por S/ 0")
    noEsPago("texto vacío", "")

    println()
    println("Resultado: ${total - fallas} de $total OK")
    if (fallas > 0) { println("HAY $fallas FALLAS"); kotlin.system.exitProcess(1) }
}
