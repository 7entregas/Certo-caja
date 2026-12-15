# 06 · Diseño de la pantalla de caja (decidido 8/12/2026)

Prototipo táctil (referencia oficial): https://claude.ai/artifact/UBTJdL5VRkc94Aa29EZmCM — versión 14. Al construir la pantalla dentro de la app Android se usan los mismos principios y componentes.

**App Android (Certo Lector):** misma estructura y componentes; propuesta en https://claude.ai/artifact/371pkwrjZmEmvzM2JW5LeJ (12/12). Cambia solo: estado "Leyendo Yape" en vez de "Lector", hoja de estado de este teléfono, menú → Este celular y Permisos, "Cerrar sesión", y la pantalla que se enciende sola con cada pago.

## Identidad: ticket (aprobada 12/12/2026)
Se eligió entre tres direcciones (ticket, sello, visor de caja registradora): https://claude.ai/artifact/9VzFrUsebxo2e4AkPNdV4f. Ganó **ticket, sin sello**.
- **Números** (hora, montos, código) en **Sofia Sans Extra Condensed** 800, como un ticket impreso. Textos con la letra del propio aparato (desde 15/12): Roboto en Android, San Francisco en iPhone, Segoe en Windows.
- **Cada pago sale como un ticket de papel** (#F1F3EE, borde inferior dentado) desde una ranura arriba; baja en 0,9 s. El fondo **no** cambia de color al pagar.
- Ticket de Yape: "Yape recibido", hora, monto, nombre, línea punteada, "Código de seguridad" grande. Desde Plin: "Recibido desde Plin", nombre completo, "Sin código, revisa el nombre completo". Prueba: "Prueba, no es un pago real".
- En reposo, bajo la hora: fecha y el negocio con la marca de Certo (círculo con check), pequeña.
- Se descartó el sello "pago verificado": le quitaba protagonismo al panel de pagos.
- Aplicado en el prototipo del Lector y en la caja web (`index.html`, en la rama de trabajo, 13/12; copia de revisión con datos simulados: https://claude.ai/artifact/S2zGb5TJrfRixngfaw5og5). **Pendiente** la app Android.
- En la caja web el menú no tiene "Tu plan" (aún no hay cobro) ni "Este celular"; "Pagos de prueba" va en Cada día y "Estado de Certo" junta conexión y lector.

## Principios
- Lo único que debe llamar la atención es el **pago**. Nada decorativo compite con él.
- Pensada para verse **8 horas sin estrés** y gastar poca energía: fondos oscuros con color (no gris, no negro puro), nada se mueve en reposo, sin efectos de vidrio ni animaciones repetidas, sonido suave de dos notas.
- Verde, ámbar y rojo se reservan **solo** para el estado.
- Sin "cara de IA": nada de cajitas por todos lados, etiquetas tipo pastilla, separadores "·" ni letra Inter. Letra de textos: **la del sistema** (como WhatsApp); la propia de Certo solo en números.
- Movimiento (criterio Emil Kowalski): un solo momento memorable (la entrada del monto), curvas ease-out y de cajón, cerrar capas arrastrando por velocidad, botones que ceden al presionarlos.

## Acceso
Historial y Cierre se ven en todos los aparatos del negocio, **sin clave** (ej.: el jefe pide a Manuel revisar el pago de la señora Juana y Manuel lo hace al momento).

## Estructura
- **Arriba:** menú hamburguesa (izquierda) y estado (derecha): "En línea" y "Lector" con puntos de color, "revisado hace N s". Tocar el estado explica los colores.
- **Tab bar:** Historial (izquierda), **Caja** (centro), Cierre (derecha). Punto verde en Caja si llegó un pago estando en otra pestaña; punto ámbar en Cierre si hay eventos por revisar.
- **Caja:** en reposo, hora grande, fecha y negocio. Al llegar un pago, el monto toma el lugar de la hora 20 s y el fondo se ilumina en un tono del tema. "Pagos de hoy" es un panel que se sube o baja (se recuerda). Un pago nuevo **no saca** al usuario de Historial o Cierre: suena y aparece un aviso corto.
- **Alertas:** ámbar al primer fallo; rojo a pantalla completa con voz si sigue; "Conexión recuperada" y pagos "con retraso". Lector caído: ámbar "en reposo" y luego rojo (umbrales en `05-caja-web.md`).
- Nombre del celular: "Teléfono lector de pagos" ("Lector" en pantalla).

## Historial
- Campos **Nombre o inicial** (sin importar mayúsculas ni tildes) y **Monto** (teclado numérico); se filtra al escribir.
- Sin monto exacto: "No hay pagos de S/ X. Estos tienen un monto parecido" (±10 % o ±S/ 2).
- Rango: Hoy, Ayer, **7 días (defecto)**, 2 meses, Elegir fecha. "Limpiar búsqueda".
- Columnas fijas: Hora, Nombre, Código (grande), Monto. Separadores de día con total.
- El cajero no se muestra; cada pago guarda su turno y sale en el CSV.
- Retención: 2 meses; recordatorio mensual de descarga.

## Cierre de caja
- Modo "Por día" o "Por turnos" (lista de cajeros; "¿Quién atiende?" y caja inicial). Sin cierre manual → cierre automático a medianoche.
- Orden de la pantalla (12/12, propuesta: https://claude.ai/artifact/76wtDLaPeZBQWHQQcz2NaX):
  1. **Avisos en una sola línea** con punto ámbar ("N avisos por revisar", "Ver"). Al tocar se abren: lector sin señal y Yape no leído ("Agregar pago" / "Revisado"), pago con retraso ("Ver detalle" / "Revisado").
  2. **Ticket del turno**: total en grande, "N pagos digitales", Yape y Desde Plin con cantidad y monto, caja inicial; arriba "Hasta HH:MM" (último pago).
  3. **Ventas por hora**: barras en tono apagado (no verde); la hora actual en claro.
  4. Botón **Cerrar turno** / Cerrar caja del día.
  5. **Cierres anteriores** en una sola línea ("Último: Sáb 12 dic, S/ X"). Al tocar sube una hoja desde abajo con los últimos 2 meses agrupados por día (total del día y debajo cada turno); cada turno abre su boleta, con "Volver a cierres anteriores".
- **Cerrar** en máx. 3 pasos con "Atrás": (1) eventos pendientes; (2) "¿Cuánto efectivo hay en la caja?" como un solo total, con salidas y "Cerrar sin contar efectivo"; (3) boleta: digital, caja inicial, contado, salidas, efectivo vendido = contado − inicial + salidas, total vendido = digital + efectivo vendido; "El efectivo lo anotó X; Certo no lo verifica".
- Al terminar: "Turno cerrado. Buen trabajo, X", enviar por WhatsApp, deshacer 10 min, abrir turno. Diferencias en tono neutro.
- Pendiente: boleta de cierre en estilo ticket.

## Menú (orden aprobado 12/12/2026)
Arriba: identidad del negocio con una línea de estado (punto de color, "Leyendo Yape, en el mostrador"). Grupos:
- **Cada día:** Revisión de inicio (caja) o Permisos (lector); Estado de Certo.
- **Tu negocio:** Quién atiende la caja (por día / por turnos, cajeros); Descargar pagos; Este celular (solo lector).
- **Pantalla:** Apariencia; Sonido y voz.
- **Ayuda:** Ayuda por WhatsApp; Privacidad y términos.
- **Cuenta:** Tu plan (prueba gratis, días que quedan); Cerrar sesión (rojo, con confirmación).
- Luego la versión. "Simular estados" solo existe en el prototipo, al final.
Subpantallas entran desde la derecha con "‹ Ajustes"; se vuelve también deslizando a la derecha.

## Temas
| Tema | Fondo | Fondo al pagar | Separador |
|---|---|---|---|
| Certo (defecto, marca; clave `azul`) | #1B2125 grafito | #1D3A2D | #9CC9B5 |
| Verde bosque | #14302A | #1B4536 | #9CD4E2 |
| Fucsia | #4A1335 | #5F1A45 | #F4AACD |
| Papel (clave `claro`) | #E6E9E3 | #D6ECDD | #2F6B52 |

Las claves en la base (`azul`, `claro`) no cambian: solo cambian los colores y el nombre que se ve, así ninguna cuenta ni pantalla vieja se rompe.

**Pantalla Caja (13/12):** en reposo, si hay pagos hoy, la hora se achica y el último Yape (o la última prueba si no hay reales) se ve en grande con "hace X minutos". Cada pago llega en su propio ticket (se probó una llegada a pantalla completa y el autor la descartó). "Pagos de hoy" es papel de ticket: fondo papel, líneas punteadas, montos en letra condensada y "prueba" como sello. Tamaño del texto: Normal, Grande y Muy grande (`certo.big` = 0, 1 o 2).

El fucsia se mantiene rosado, no morado, para no confundirse con Yape.

## CSV del dueño
Fecha, hora, monto, nombre, código, origen, turno, cajero, con retraso, agregado a mano, revisado, prueba.
