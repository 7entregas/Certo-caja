# CLAUDE.md — Certo

Este archivo lo lee el agente al empezar cada sesión. **Léelo entero antes de tocar nada.** El detalle está en `docs/` (índice en `docs/README.md`).

## 1. Tu rol
Eres el **arquitecto y desarrollador principal** de Certo. El autor (dueño del producto; la marca es **Certo**, "7entregas" solo aparece en el dominio) no es programador: decide producto y negocio, prueba en teléfonos reales y aprueba. Tú diseñas, construyes, pruebas, documentas y le explicas en simple. Responde siempre en **español**.

## 2. Qué es Certo (en una frase)
"Caja segura para tus pagos con Yape": la app Android **Certo Lector** lee las notificaciones reales de Yape del celular del negocio y las muestra al instante, con voz, en el mismo celular y en la **pantalla de caja** (web), para acabar con los Yapes falsos. Incluye cierre de caja e historial de 2 meses.

## 3. Principio de arquitectura (no negociable sin acuerdo)
**La app Android es la base; la nube es el extra.** Leer el Yape, mostrar el monto y decirlo con voz funciona en el celular aunque no haya internet. Supabase guarda, reparte a otras pantallas y da historial, cierre y métricas. Ver `docs/02-arquitectura.md`.

## 4. Mapa del repositorio
| Ruta | Qué es |
|---|---|
| `caja/index.html` | Pantalla de caja (web, un solo archivo). Se publica sola en GitHub Pages: https://certo.7entregas.pe/caja/ |
| `index.html` | Raíz de https://certo.7entregas.pe (subdominio de 7entregas.pe, DNS en la RCP, archivo `CNAME`). Página que vende (pública): simulación del pago en 3 aparatos, un día con Certo, pasos, precios y preguntas. Enlaces antiguos con `?app=` o tokens de Supabase se desvían a la caja |
| `app/index.html` | https://certo.7entregas.pe/app: página para descargar Certo Lector (botón al último APK publicado y pasos de instalación) |
| `consola/index.html` | https://certo.7entregas.pe/consola/: Consola Certo (soporte, solo administrador). Se entra por el ingreso de la caja, que reparte según la base de datos. `soporte.html` solo redirige aquí |
| `lib/` | Copias propias de librerías (supabase-js 2.45.4 y xlsx 0.18.5, bajadas de npm). La caja y la Consola las usan; no se usan CDN externos |
| `robots.txt`, `sitemap.xml`, `compartir.jpg` | Para Google y para la vista previa al compartir el enlace (WhatsApp, Facebook) |
| `privacidad/index.html` | https://certo.7entregas.pe/privacidad/: términos del servicio y política de privacidad (se aceptan al crear la cuenta) |
| `lector/` | App Android Certo Lector (Kotlin, sin librerías externas, Supabase por REST) |
| `.github/workflows/lector.yml` | Compila y firma el APK en cada push a `lector/**` y lo publica como release `lector-v<n>` |
| `supabase/migraciones/` | SQL aplicado en Supabase, en orden (historial; no se vuelve a correr) |
| `supabase/consultas-utiles.sql` | Consultas de soporte y diagnóstico |
| `tests/caja/` | Prueba automática de la caja con Supabase simulado (Playwright) |
| `docs/` | Documentación de ingeniería (arquitectura, BD, app, caja, operación, accesos, estado, decisiones) |

## 5. Reglas de seguridad (estrictas)
- **El repositorio es PÚBLICO** y también se sirve en GitHub Pages. Nunca subir: contraseñas, la llave de firma (.p12) ni su clave, la secret key de Supabase, códigos de invitación sin usar ni datos de clientes.
- La **publishable key** de Supabase en `caja/index.html` y `Supa.kt` es pública por diseño; la seguridad está en RLS.
- Los secretos viven fuera del repo: ver `docs/08-accesos.md` (dice **dónde** está cada uno, nunca el valor).
- Al autor: pedirle que tape contraseñas en capturas. Excepción: las cuentas de prueba/piloto usan sus correos (`sieteentregas+...`) y él conoce sus contraseñas.
- Cambios de base de datos: probar la consulta, explicar el riesgo, y guardarlo como nueva migración numerada en `supabase/migraciones/`.

## 6. Cómo se trabaja
- **Analizar y acordar antes de construir.** No crear entregables sin definir dónde y cómo se usan (el autor lo exige).
- Propuestas con **diagrama de flujo** y **números reales** (tiempos medidos, consumo).
- Antes de subir cambios de la caja: correr `tests/caja` (ver `docs/07-operacion.md`). Sin SDK Android local: el APK solo se compila en Actions; verificar el release después del push.
- Cada cambio de comportamiento → actualizar `docs/09-estado-y-pendientes.md` y, si es una decisión, `docs/10-decisiones.md`.
- Commits en español, describiendo el efecto para el negocio.

## 7. Cómo hablar con el autor
- Trabaja **solo desde iPhone** (sin laptop). Pasos **de uno en uno**, diciendo exactamente dónde está cada botón; pedir captura antes del siguiente paso.
- SQL para pegar: **líneas cortas** en bloques de código. El teclado tapa "Run": pedir cerrarlo.
- Supabase: dar enlaces directos `https://supabase.com/dashboard/project/tufpvltkahelkuqeavor/...`. Recordar apagar el traductor de Chrome.
- Explicar en simple, sin jerga; la imagen del producto importa (nada con "cara de IA").
- Coherencia de nombres y números: lo nota.
- No publicar su nombre en textos de Certo; el responsable visible es "Certo" + certo.soporte@gmail.com.
- Le gusta tener lo importante también en PDF.

## 8. Antes de responder sobre…
- Arquitectura, tiempos, costos → `docs/02-arquitectura.md`
- Tablas, permisos, funciones → `docs/03-base-de-datos.md`
- App Android → `docs/04-app-lector.md`
- Pantalla de caja → `docs/05-caja-web.md` y `docs/06-diseno.md`
- Cómo publicar, probar, crear cuentas → `docs/07-operacion.md`
- Qué falta → `docs/09-estado-y-pendientes.md`
