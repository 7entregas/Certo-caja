# 09 · Estado y pendientes

*Corte: 12/12/2026 (Lima).*

## Avance
| Área | Estado |
|---|---|
| Base de datos | ✅ 6 tablas, RLS, funciones, disparador de cuentas, tiempo real |
| Cuentas con código de invitación | ✅ Probado el 9/12 |
| Caja web | ✅ Ingreso, caja, historial, cierre (día y turnos), eventos, descarga, 4 temas, reconexión, pruebas marcadas, "Lector en reposo" |
| App lector | ✅ v5 publicada: lectura de Yape oficial, cola, señal de vida, Guardia, Despertador, Mostrador, modos |
| Pruebas reales | ✅ Yape real en Galaxy A51 (8–9/12, versiones anteriores). ⏳ v5 en Redmi 13 sin probar a fondo |
| Firma fija | ✅ Desde v3 |
| Panel de soporte | ✅ Base lista (migración 009, 13/12) y página `soporte.html` probada con datos simulados. ⏳ Crear la cuenta certo.soporte en Supabase y darle acceso; la ficha del celular llega con la v7 |
| Dirección propia | ✅ DNS listo: `certo.7entregas.pe` → GitHub (13/12). Caja movida a `/caja/`; la app v7 ya apunta ahí. ✅ Publicado (13/12), DNS comprobado por GitHub, URL de Supabase Auth cambiada. ⏳ GitHub emitiendo el certificado: luego marcar "Enforce HTTPS" y recién instalar la v7 en el Redmi |
| Descarga de la app | ✅ https://certo.7entregas.pe/app (13/12): botón al último APK y pasos de instalación; en iPhone avisa que es solo para Android |
| Caja en pantalla grande | ✅ Publicado (13/12): menú a la izquierda, lista de pagos al lado (sin total), Historial con búsqueda y tabla, Caja del día en dos columnas. La pantalla Caja ya no muestra totales en ningún tamaño |
| Ojo en la contraseña | ✅ 13/12: ingresar y crear cuenta tienen un ojo para ver lo que se escribe; al enviar se vuelve a ocultar |
| Nuevo diseño de la caja | ✅ 13/12: colores Certo (grafito) y Papel, último pago en grande, lista en rollo de ticket, letra Muy grande. Falta: boleta de cierre para imprimir (idea F) y llevar los colores a las pantallas propias de la app en la próxima versión |
| Interruptores del dueño | ⏳ Por construir: "Mostrar Historial / Caja del día en otras pantallas" (Sí/No) desde la app; en su celular el dueño ve todo. Solo caja web + base de datos, sin otra versión de la app |
| Documentación | ✅ Este repositorio (12/12) |

## Pruebas pendientes (siguiente sesión)
**Prueba de bloqueo con lector-v5 en el Redmi 13** (Bodega de prueba):
1. En la app: confirmar "Versión 1.0.5", permiso de notificaciones en verde, "Alarmas y recordatorios" permitido.
2. Elegir **"En el bolsillo"** → debe aparecer el aviso fijo "Certo está protegiendo tus pagos".
3. Bloquear 10 min sin tocar. El agente consulta `negocios.lector_visto` cada minuto (`supabase/consultas-utiles.sql`).
4. Medir huecos entre señales y batería consumida. Repetir con **"En el mostrador, cargando"**.
5. Con los datos, calibrar los umbrales 90 s / 5 min de la caja.

**Medición 1 (12/12, 20:43–20:53, Redmi 13 bloqueado, modo Bolsillo, cargando):** señal cada ~61 s, intervalo máximo ≤ 109 s, 0 cortes > 150 s. Ojo: cargando, Android no entra en sueño profundo (Doze), así que esto vale para el caso "mostrador cargando", no para el bolsillo real.
**Medición 2 (noche 12→13/12, 22:53 a 08:50, Redmi 13 bloqueado, modo Bolsillo, Certo detrás de Facebook, SIN cargador):** 955 señales en casi 10 h; **intervalo máximo 63 s**, 0 huecos > 90 s. Es el caso difícil (Doze con el teléfono quieto y desconectado) y pasó: el bolsillo real funciona en el Redmi 13. Registro temporal (migración 007) borrado con la 008. Falta: medir cuánta batería gasta Certo en una noche.
**Hecho:** el bolsillo real (desenchufado y quieto toda la noche) pasó en la medición 2; batería: 90 % al dormir (~22:45) → 70 % al despertar (~08:00), o sea ~20 % en ~9 h (~2,2 %/h para TODO el teléfono, Facebook incluido); falta ver cuánto de eso es Certo en Ajustes → Batería. Samsung: se probará en campo con los pilotos (decisión del autor, 13/12).

Luego: **Yape real con v5** en el primer negocio piloto (el Redmi no tiene Yape).

## Hoja de ruta
| # | Tarea | Prioridad |
|---|---|---|
| 1 | Prueba de bloqueo en el Redmi (arriba) | Alta |
| 2 | Pantalla que se enciende con cada pago (tipo llamada) + diseño del Mostrador con el sistema de `06-diseno.md` (identidad ticket, menú y Cierre aprobados el 12/12; publicado en la caja web el 13/12; en la app v7 por publicar: la caja dentro de la app; falta la boleta en estilo ticket) | Alta |
| 3 | Aviso cuando llegue un Yape que no se pudo leer: ✅ evento `no_leido` en Supabase + caja (12/12, app por instalar). ⏳ Correo a certo.soporte@gmail.com (falta servicio de envío) | Alta, antes del piloto |
| 4 | Aviso "Hay una versión nueva" en la app | Media |
| 5 | Guía del piloto: "Permitir ajustes restringidos" y ajustes Xiaomi/Samsung | Antes del piloto |
| 6 | Limpiar datos de prueba | Antes del piloto |
| 7 | Piloto con 5 negocios | — |
| 8 | Borrado automático de pagos > 2 meses (pg_cron) | Media |
| 9 | Privacidad y términos en la caja + aceptación al crear cuenta | Media |
| 10 | Play Store: cuenta de desarrollador y prueba cerrada (12 testers × 14 días) | Paralelo |
| 11 | Modo chofer / pantalla remota con push (Firebase) | Después del piloto |
| 12 | Reglas de lectura descargables desde Supabase | Después |
| 13 | Supabase Pro, SMTP propio, formalizar | Con ventas |

## Deuda técnica (revisión del arquitecto, 12/12)
| Tema | Riesgo | Propuesta |
|---|---|---|
| ~~`negocios` en la publicación de tiempo real~~ | — | ✅ 12/12, migración 006 |
| Lector y pantallas comparten la misma cuenta | Medio: alguien con la sesión de una pantalla podría insertar un pago por REST | Rol/llave separada para el lector o marcar en el servidor el origen del pago |
| `index.html` de ~940 líneas en un archivo | Mantenimiento | Separar en módulos cuando se rediseñe |
| ~~Sin pruebas automáticas del lector (Parser)~~ | — | ✅ 12/12: `tests/lector/` (18 casos, formatos A y B reales del 06/12) y `pruebas-lector.yml` en Actions |
| ~~`lector.yml` publicaba el APK con cualquier push a `lector/**` en cualquier rama~~ | — | ✅ 12/12: solo desde `main`, solo si cambia `lector/**` y solo si pasa la prueba de lectura |
| Avisos no reconocidos solo en el celular | — | ✅ Se suben como evento (12/12); falta el correo |
| Nombres reales en los pagos simulados de la caja (historial de git) | Bajo: ya no están en el archivo actual (12/12), siguen en commits viejos | Aceptado; reescribir el historial no vale el riesgo |
| Confirmación de correo apagada | Cuentas con correos falsos | SMTP propio antes de vender |
| Sin copias de seguridad (plan gratis) | Pérdida de datos | Plan Pro con ventas; mientras, el dueño descarga CSV |
