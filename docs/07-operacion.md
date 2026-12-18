# 07 · Operación (cómo se hace cada cosa)

## Publicar la caja web
1. Editar `caja/index.html`.
2. Correr la prueba automática (abajo). Todo debe salir `OK`.
3. Commit y push a `main`. GitHub Pages publica en 1–2 min.
4. Comprobar en https://certo.7entregas.pe/caja/ (en el iPhone, recargar).

## Publicar una versión del lector (APK)
1. Editar archivos en `lector/`.
2. Commit y push a `main` → Actions corre la prueba de lectura de Yape y, si pasa, compila, firma y publica el release `lector-v<n>`. Si la prueba falla, **no** se publica. Desde otras ramas nunca se publica: ahí corre `revision-lector.yml`, que compila sin firmar para detectar errores.
3. Verificar: `gh api repos/7entregas/Certo-caja/releases/latest --jq .tag_name` (la API GraphQL y la de Actions pueden estar bloqueadas por el proxy del agente; usar REST de releases).
4. Al autor: abrir el enlace de descarga fija en el Android, instalar **encima** (misma firma), confirmar "Versión 1.0.<n>" en la app.

## Cambios en la base de datos
1. Revisar el estado actual (conector Supabase `execute_sql`, proyecto `tufpvltkahelkuqeavor`).
2. Escribir el SQL como nueva migración: `supabase/migraciones/NNN-descripcion.sql`.
3. Aplicarlo (conector Supabase o el autor en el SQL Editor, en líneas cortas).
4. Actualizar `docs/03-base-de-datos.md`.

## Prueba automática de la caja
Requiere Python con Playwright y Chromium.
```bash
pip install playwright --break-system-packages && python -m playwright install chromium
python tests/caja/prueba_caja.py
# en la nube del agente (Chromium ya instalado, otra versión):
CERTO_CHROMIUM=/opt/pw-browsers/chromium python3 tests/caja/prueba_caja.py
```
Levanta un servidor local con `caja/index.html`, reemplaza supabase-js por `tests/caja/mock-supabase.js` (Supabase simulado: consultas, canales, `__insertPago`, `__killChannels`) y comprueba pagos reales, pruebas, cierre, reconexión y estados del lector.

## Prueba automática de la lectura de Yape (lector)
`bash tests/lector/correr.sh` (necesita Java y `kotlinc` 1.9.24). Compila `Parser.kt` con `tests/lector/PruebaParser.kt` y comprueba montos, nombres, códigos y avisos que no son pagos. En GitHub corre sola (`pruebas-lector.yml`) al cambiar `Parser.kt` o la prueba; **no** publica APK. Si Yape cambia sus textos: agregar el texto nuevo como caso (con nombre inventado) antes de tocar `Parser.kt`.

## Crear un negocio nuevo (piloto)
1. Crear código: `insert into public.invitaciones (codigo, nota) values ('CERTO-XXXX-XXXX','nombre del negocio');` — 8 letras/números al azar sin 0, O, 1, I ni L. Entregar el código solo en PDF; nunca en el repositorio ni en el chat.
2. El negocio entra a la caja → "Crear cuenta" → código + correo + contraseña + nombre del negocio. El disparador crea el negocio.
3. En el Android: instalar el APK, ingresar con el mismo correo, dar permisos (ver `04-app-lector.md`), elegir modo.
4. Ver códigos usados: `select codigo, nota, usado_en from public.invitaciones;`
5. Sin código no se puede crear cuenta (migración 010), tampoco con "Add user" del panel de Supabase. Para una cuenta a mano (soporte, pruebas) crearla por SQL con `raw_app_meta_data` = `{"provider":"email","providers":["email"],"creado_a_mano":true}`; esa cuenta no tiene negocio.

## Invitar pilotos por WhatsApp (18/12)
El autor guardó estos mensajes como **respuestas rápidas** en WhatsApp Business (Configuración → Herramientas para empresas → Respuestas rápidas). En un chat se escribe `/` y se elige. WhatsApp Business no programa envíos a una persona: los seguimientos se recuerdan con la app Recordatorios del iPhone. No usar apps de terceros para programar (riesgo de bloqueo del número).

| Atajo | Cuándo | Nota |
|---|---|---|
| `Invitar` | Primer contacto | Lleva el enlace a la página principal (sale la imagen `compartir.jpg`). Preguntar antes si su celular de Yape es Android |
| `Instalar` | Si acepta | Cambiar `[CÓDIGO]` por un código del PDF del autor (uno por negocio, se usa una sola vez; solo por chat privado) |
| `Restringido` | Si Android dice "Ajuste restringido" | Mismos pasos que `/app` |
| `Seguimiento` | Al día siguiente | Pide su opinión antes del lanzamiento del 06/01/2027 |
| `RecordarCupos` | Si no respondió en 2 días | Ofrece instalar juntos por llamada |

No se prometió precio después de la prueba (pendiente de decidir).

## Consola Certo (panel de soporte)
https://certo.7entregas.pe/consola/ (no aparece en buscadores; la dirección antigua `soporte.html` lleva ahí). **Un solo ingreso**: se entra por "Ingresar" (/caja/) con la cuenta administrador; si la cuenta no tiene negocio y está en la tabla `soporte`, la caja la pasa a /consola/. Sin sesión, /consola/ manda a /caja/; un negocio que la abre vuelve a su caja. Comparte la sesión con la caja: "Salir" cierra las dos en ese navegador.
- Diseño (18/12): arriba, en azul oscuro, una frase con el estado del día (rojo "N negocio(s) te necesita(n) ahora", amarillo "para revisar hoy", verde "están leyendo Yape") y el total de Yapes leídos hoy. Debajo, **Atiende primero** (cada negocio con problemas y lo primero que hay que hacer) y **Funcionando** (una línea por negocio con sus Yapes de hoy). En celular la ficha se abre desde abajo y se cierra con "Volver a la lista" (siempre visible arriba), tocando fuera, deslizándola hacia abajo o con el gesto de atrás del iPhone; en computadora se ve siempre a la derecha.
- Muestra cada negocio ordenado por urgencia (rojo: sin señal > 2 h, nunca conectado, sin permiso de lectura o sin Yape; ámbar: sin señal 3 min–2 h, ahorro de batería, app desactualizada, Yapes no leídos, pagos en cola, caja sin configurar) y al tocarlo, **qué hacer** en palabras simples.
- Solo conteos y fechas: nunca nombres de quien paga ni montos (Ley 29733).
- Dar acceso a una cuenta (SQL Editor): `insert into public.soporte (usuario_id, nota) select id, 'Certo soporte' from auth.users where email = '...';`
- Quitar acceso: `delete from public.soporte where usuario_id = (select id from auth.users where email = '...');`
- Se actualiza solo cada minuto. La ficha del celular llega desde la app v7; con v6 o menos solo se ve la señal.

### Verificación en dos pasos (desde el 18/12)
- La primera vez, la Consola muestra cómo agregar Certo a Google Authenticator (botón directo, clave para pegar o QR). Después solo pide el código de 6 números.
- La base de datos no entrega datos a la Consola sin el código (migración 016). `es_soporte()` sigue sin pedirlo: solo sirve para repartir el ingreso.
- 30 minutos sin tocar la Consola: se cierra la sesión. Al volver se entra otra vez con contraseña y código.
- **Si se pierde el celular con Google Authenticator:** Supabase → Authentication → Users → certo.soporte@gmail.com → borrar el factor MFA. La próxima vez la Consola pedirá activarlo de nuevo.

## Diagnóstico rápido
Ver `supabase/consultas-utiles.sql`: última señal de cada lector, pagos de hoy, retrasos, eventos.

## Pantalla en modo de prueba
En la caja, "Herramientas de prueba" crea pagos con huella `prueba-` (no cuentan en totales).

## Mantenimiento programado de Supabase
15/12/2026, 09:15–10:15 (Lima): la caja y el lector pueden fallar; los pagos quedan en la cola del celular.
