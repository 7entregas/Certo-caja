# 06 · Diseño de la pantalla de caja (decidido 8/12/2026)

Prototipo táctil (referencia oficial): https://claude.ai/artifact/UBTJdL5VRkc94Aa29EZmCM — versión 14. Al construir la pantalla dentro de la app Android se usan los mismos principios y componentes.

**App Android (Certo Lector):** misma estructura y componentes; propuesta en https://claude.ai/artifact/371pkwrjZmEmvzM2JW5LeJ (13/12). Cambia solo: estado "Leyendo Yape" en vez de "Lector", hoja de estado de este teléfono, menú → Este celular y Permisos, "Cerrar sesión", y la pantalla que se enciende sola con cada pago.

## Principios
- Lo único que debe llamar la atención es el **pago**. Nada decorativo compite con él.
- Pensada para verse **8 horas sin estrés** y gastar poca energía: fondos oscuros con color (no gris, no negro puro), nada se mueve en reposo, sin efectos de vidrio ni animaciones repetidas, sonido suave de dos notas.
- Verde, ámbar y rojo se reservan **solo** para el estado.
- Sin "cara de IA": nada de cajitas por todos lados, etiquetas tipo pastilla, separadores "·" ni letra Inter. Letra: **Geologica**.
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
- Durante el día: pagos digitales, caja inicial, último pago, ventas por hora.
- "Revisa estos eventos antes del cierre": lector sin señal ("Agregar pago" / "Revisado"), pago con retraso ("Ver detalle" / "Revisado").
- **Cerrar** en máx. 3 pasos con "Atrás": (1) eventos pendientes; (2) "¿Cuánto efectivo hay en la caja?" como un solo total, con salidas y "Cerrar sin contar efectivo"; (3) boleta: digital, caja inicial, contado, salidas, efectivo vendido = contado − inicial + salidas, total vendido = digital + efectivo vendido; "El efectivo lo anotó X; Certo no lo verifica".
- Al terminar: "Turno cerrado. Buen trabajo, X", enviar por WhatsApp, deshacer 10 min, abrir turno. Cierres anteriores con su boleta. Diferencias en tono neutro.

## Menú
Identidad del negocio, "Prueba gratis, quedan N días", y grupos: **Pantalla** (Apariencia, Sonido y voz), **Funcionamiento** (Lector, Conexión, Revisión de inicio, Cierre de caja), **Soporte** (Ayuda, Privacidad y términos), Salir (rojo, con confirmación). Subpantallas entran desde la derecha con "‹ Ajustes".

## Temas
| Tema | Fondo | Fondo al pagar | Separador |
|---|---|---|---|
| Azul noche (defecto, marca) | #13233A | #1C3A5E | #93BBF0 |
| Verde bosque | #14302A | #1B4536 | #9CD4E2 |
| Fucsia | #4A1335 | #5F1A45 | #F4AACD |
| Claro día | #EDF1F5 | #DCEFE3 | #2F5FB3 |

El fucsia se mantiene rosado, no morado, para no confundirse con Yape.

## CSV del dueño
Fecha, hora, monto, nombre, código, origen, turno, cajero, con retraso, agregado a mano, revisado, prueba.
