# 05 · Pantalla de caja (web)

- **Pantalla grande** (≥ 1000 px de ancho y horizontal: laptop, tablet echada): menú de 3 botones en columna a la izquierda; Caja en dos columnas (hora y ticket del pago / lista de pagos de hoy siempre abierta, sin total); Historial con búsqueda a la izquierda y tabla a la derecha; Caja del día con el ticket a la izquierda y avisos, ventas por hora, cerrar y cierres anteriores a la derecha. En celular y en la app no cambia nada.
- **Contraseñas:** cada campo de contraseña lleva un ojo para mostrarla u ocultarla (se arma solo con JS para todo `input[type=password]`); al enviar el formulario vuelve a ocultarse.
- **Archivo:** `caja/index.html` (todo en uno: HTML, CSS, JS). Publicado por GitHub Pages en https://certo.7entregas.pe/caja/ (se actualiza solo al hacer push a `main`). La raíz `certo.7entregas.pe` es para la página pública; mientras no exista, lleva a la caja conservando `?app=lector`.
- **Dependencia:** supabase-js 2.45.4 desde CDN. Constantes `SUPABASE_URL` y `SUPABASE_KEY` (publishable) al inicio del script.
- **Sesión:** persistente con renovación automática; la sesión es del negocio.

## Funciones
- Ingreso, **Crear cuenta** con código de invitación, "¿Olvidaste tu contraseña?" (soporte por WhatsApp).
- **Revisión de inicio** (sonido, pantalla, red).
- **Caja:** hora en reposo; al llegar un pago, monto grande 20 s, sonido de dos notas y voz.
- **Pagos de hoy**, **Historial** (2 meses, búsqueda por nombre y monto, rangos).
- **Cierre:** modos "Una sola persona" (día) y "Por turnos"; caja inicial, salidas, efectivo contado, boleta, WhatsApp al dueño, deshacer 10 min, cierres anteriores, pagos sin turno, cierre automático a medianoche.
- **Eventos por revisar:** lector sin señal, pagos con retraso, caídas de la pantalla, **avisos de Yape que Certo no pudo leer** (con su texto); "Agregar pago" manual. Herramientas de prueba: "Simular Yape no leído".
- **Descargar pagos** (Excel/CSV, con columna "Prueba").
- 4 temas. Herramientas de prueba (pagos con huella `prueba-`).

## Conexión y vigilancia
| Mecanismo | Valor |
|---|---|
| Canal en vivo | `postgres_changes` de pagos (no escucha `negocios`) |
| Reintento del canal | 5 s tras error/cierre; vigilante cada 5 s (resuscribe si no está SUBSCRIBED y pasaron > 15 s) |
| Al volver a la pestaña / desbloquear | `alVolver()`: ping, resuscribe si estuvo oculta > 10 s, `catchUp()` busca pagos perdidos |
| `ping` | Cada 5 s lee `lector_visto`; cada 60 s lee todo el negocio y aplica cambios solo si cambiaron |
| Lector | < 90 s verde · 90 s–5 min ámbar "Lector en reposo" sin sonido · > 5 min rojo con voz (`REPOSO_MS`, `CAIDO_MS`) |
| Pagos tardíos | Si llegan por `catchUp` se marcan "con retraso" y generan evento |

## Pagos de prueba
Huella `prueba-`: aviso ámbar "Prueba a las HH:MM. No es un pago real", voz "Esto es una prueba", etiqueta en listas, **fuera** de totales, cierres, cierre automático y retrasos.

## Protección (desde el 18/12)
- La librería de Supabase y la de Excel se sirven desde `/lib/` (copia propia de npm, versiones fijas). Ya no se descargan de jsdelivr.
- Regla CSP en la cabecera: la caja solo puede conectarse con el proyecto de Supabase, y solo carga código propio y las fuentes de Google. Si se agrega otro servicio externo, hay que sumarlo a esa regla.
- Si alguien mete la caja dentro de otra página, la caja se oculta y se abre sola.
- `noindex`: no sale en Google.

## Pruebas
`tests/caja/` — Playwright con un Supabase simulado. Ver `07-operacion.md`.

## Pendiente
- Pasar al diseño completo de `06-diseno.md` donde aún no coincida.
- Menú → Privacidad y términos; línea de aceptación al crear cuenta.
- Aviso mensual para descargar respaldo.


## Dentro de la app Certo Lector (`?app=lector`)
Solo si la URL trae `?app=lector` **y** existe el puente `window.CertoApp` (la app lo pone):
- La voz va por `CertoApp.decir` (la app usa su TTS).
- `window.certoLocal({huella, monto, nombre, codigo, formato, en, prueba})`: la app pasa cada Yape leído en el celular; se muestra al instante (aunque haya alerta de conexión). Cuando el mismo pago llega de Supabase se une por la **huella** (sin duplicar, sin segunda voz).
- Estado: "Leyendo Yape" / "Sin leer Yape" en vez de "Lector".
- Menú: Permisos y Este celular abren el panel de la app; "Enviar un pago de prueba" manda una notificación real de prueba; no hay "Descargar pagos" (se hace desde la caja en otro aparato); "Cerrar sesión" cierra también el lector.
- Prueba automática: sección 8 de `tests/caja/prueba_caja.py`.
- v8: si `CertoApp.rol()` es `pantalla`, el menú se ve como en un navegador (sin Permisos ni prueba del lector) y "Este celular" dice "Solo pantalla".

## Lector de Yape (desde 15/12)
Menú → Tu negocio → **Lector de Yape** (uno por cuenta, migración 012): muestra el de la tabla `lectores` (modelo, última señal, fecha) con **Quitar** (borra la fila; ese celular deja de guardar pagos). Cada lector nuevo llega en vivo como aviso "Se conectó un lector nuevo: (modelo)" y queda por revisar en Caja del día (evento `lector_nuevo`, botón "Lo reconozco").
