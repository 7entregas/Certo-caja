# 01 · Producto y negocio

## Qué es
**Certo** — "Caja segura para tus pagos con Yape". Lima, Perú. La marca es **Certo**; "7entregas" solo aparece en el dominio (`certo.7entregas.pe`).

**Problema:** en horas punta los clientes muestran Yapes falsos (capturas editadas, apps truchas) y el cajero no tiene tiempo de revisar el celular del negocio.

**Solución:** el celular Android que recibe los Yapes del negocio tiene **Certo Lector**, que lee la notificación real de Yape y la muestra al instante, con voz, en el propio celular y en una **pantalla de caja** (cualquier aparato con navegador). Si no apareció en Certo, no llegó.

**Extras:** cierre de caja que reemplaza el cuaderno (por día o por turnos), historial de 2 meses con búsqueda, descarga de pagos (Excel/CSV) para el dueño.

## Para quién (tipos de negocio)
Bodega/minimarket, puesto de mercado, restaurante/pollería, chofer de transporte, emprendedor/delivery. Análisis de riesgo por tipo en `02-arquitectura.md §6`.

## Alcance actual
- Solo **Yape** como cuenta receptora (Plin a bancos: se evalúa después del piloto).
- El lector tiene que ser **Android** (minSdk 26 = Android 8). Cualquier aparato sirve de pantalla.
- En resúmenes se dice "Billetera digital"; en el detalle, Yape/Plin.

## Precio
- **Planes (decisión del 18/12, ver `10-decisiones.md`), todos con lo mismo incluido y 15 días de prueba gratis:**

| Plan | Precio | Equivale al mes | Ahorro frente al mensual | Competencia |
|---|---|---|---|---|
| Mensual | S/ 14.90 | S/ 14.90 | — | VerifiPago S/ 30 |
| 3 meses | S/ 34.90 | S/ 11.63 | S/ 9.80 | Yapay S/ 55 |
| 6 meses | S/ 64.90 | S/ 10.82 | S/ 24.50 | VerifiPago S/ 90 |
| 1 año | S/ 119.90 | S/ 9.99 | S/ 58.90 | VerifiPago S/ 150 |

- Más barato que la competencia en cada plazo. Peor caso (todos anuales): Supabase Pro (≈ S/ 94 al mes) se cubre con 10 clientes. Falta ver con un contador si el precio incluye impuestos.
- **Hasta 5 pantallas por cuenta** (tele, laptop, tablet o celular), además del celular lector. En la sexta, el dueño elige cuál cerrar. ⏳ Aún no se controla en el sistema.

## Plan gratis (idea acordada el 15/12; construir después del piloto)
- **Gratis:** la app lee el Yape y lo dice con voz. No usa la pantalla de caja, el cierre ni el historial; la nube solo se usa al registrarse y para una señal pequeña al día (cuántos lo usan).
- **De pago (S/ 14.90):** pantalla de caja en otros aparatos, cierre, historial de 2 meses y avisos.
- **Registro abierto** para el plan gratis (sin código de invitación).
- **Lo de pago no se muestra** en el plan gratis: solo un botón "Pasar al plan de pago".
- **El candado va en la base** (RLS por plan), no solo en la pantalla.
- **El plan de pago se vende en la web, no dentro de la app:** Google Play exige su propio cobro (comisión) para pagos dentro de la app y puede rechazarla.
- **Pasar a pago (al inicio):** paga por Yape a Certo → manda la captura por WhatsApp → el autor lo activa desde el panel de soporte. Más adelante: cobro automático.
- **Mensajes para enganchar:** dentro de la app, solo sobre Certo (por ejemplo, cuántos Yapes leyó en el mes e invitar a la pantalla de caja). Van en los términos que se aceptan al registrarse.
- **Correo o WhatsApp con promociones:** casilla aparte y **opcional**. Si fuera obligatoria para registrarse, el permiso podría no valer por la Ley 29733 (debe ser libre). Confirmar con abogado.
- **Al vender el plan gratis, decir lo que hace** ("Certo te dice cada Yape en voz alta"). No compararlo con el de pago por privacidad: da a entender que el de pago es menos seguro, y no lo es.
- **Prueba de 7 días:** queda para más adelante.

## Piloto (versión 1)
- **5 negocios de tipos distintos**, cada uno con su propia cuenta (al menos uno de mostrador y uno de bolsillo).
- Instalación **directa por enlace** (sin Play Store). Guía en PDF "Certo guía del piloto" (falta agregar "Permitir ajustes restringidos" de Android 13+ y ajustes de Xiaomi).
- Pruebas de larga duración (horas, batería) en el primer negocio, con el autor presente el primer día.
- La web pública no es requisito del piloto.

## Canales
- **Soporte:** WhatsApp del autor primero; llamada o visita como último recurso. Correo: certo.soporte@gmail.com.
- **Web definitiva:** `certo.7entregas.pe` (dominio 7entregas.pe comprado, vence 29/11/2027, sin DNS aún; usar Cloudflare).
- **Play Store:** ver "Plan de lanzamiento" en `09-estado-y-pendientes.md`.

## Privacidad
- Responsable visible: "Certo" + certo.soporte@gmail.com, sin el nombre del autor (decisión del autor; al formalizar, la Ley 29733 pide identidad y domicilio del titular).
- Dónde se mostrará: menú de la caja → "Privacidad y términos", y una línea de aceptación al crear cuenta. Borrador: https://claude.ai/artifact/8v4E8sLF9v8XyiJHaatrqa (pausado).

## Futuro
Formalizar (RUC/EIRL), Supabase Pro con copias, SMTP propio, vista del dueño, modo chofer con push, Plin, web pública con textos legales, Indecopi, redes.
