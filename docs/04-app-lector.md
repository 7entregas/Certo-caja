# 04 · App Certo Lector (Android)

- **Paquete:** `pe.sieteentregas.certo.lector` · minSdk 26 (Android 8) · targetSdk 34 · Kotlin, **sin librerías externas**; Supabase por REST (`HttpURLConnection`).
- **Versión:** `versionCode` = número de corrida de Actions; `versionName` = `1.0.<n>`. Última: **lector-v7 = 1.0.7** (13/12/2026). Se descarga desde https://certo.7entregas.pe/app.
- **Descarga fija:** https://github.com/7entregas/Certo-caja/releases/latest/download/certo-lector.apk

## Componentes (`lector/app/src/main/java/pe/sieteentregas/certo/lector/`)
| Archivo | Tipo | Responsabilidad |
|---|---|---|
| `Lector.kt` | NotificationListenerService | Recibe notificaciones. Solo Yape oficial (`com.bcp.innovacxion.yapeapp`) y pruebas propias (`certo_prueba`). Parsea, encola, guarda último pago, sube. Con **cualquier** notificación llama `Trabajo.enFondo(forzar=false)`. Ciclo de 30 s. Al conectarse inicia Guardia y Despertador |
| `Parser.kt` | objeto | Extrae monto, nombre, código, formato A/B. Montos: `1,250.50`, `25,5`, `1.000`, `1.250,50` |
| `Trabajo.kt` | objeto | `trabajar()`: sube la cola, llama `lector_senal` con la llave, crea evento `lector` si hubo hueco > 150 s. Sin `forzar`, máx. 1 vez cada 20 s |
| `Supa.kt` | objeto | REST: login, renovación de token (2 min antes de vencer), subir pago (201/409 = ok), latido, evento |
| `Store.kt` | objeto | SharedPreferences `certo`: sesión, negocio, cola, último pago, modo |
| `Guardia.kt` | Foreground service (specialUse) | Aviso fijo "Certo está protegiendo tus pagos". START_STICKY |
| `Despertador.kt` | BroadcastReceiver | Alarma cada 60 s (exacta si hay permiso "Alarmas y recordatorios"; si no, inexacta). Wakelock 25 s. También arranca con BOOT_COMPLETED y MY_PACKAGE_REPLACED |
| `Caja.kt` | Activity (WebView) | **Pantalla principal** desde la v7: abre la caja web `https://certo.7entregas.pe/caja/?app=lector` (Historial, Caja, Cierre). Cada medio segundo revisa si el lector leyó un Yape y se lo pasa a la caja con `certoLocal(...)` (sale al instante, sin esperar a Supabase). Puente `CertoApp`: `decir` (voz con TTS de la app), `ajustes`, `prueba`, `salir`, `lugar`, `version`. En modo mostrador: encima del bloqueo y prendida mientras carga. Si la caja no carga (sin internet) abre el Mostrador. Atrás = minimizar |
| `Mostrador.kt` | Activity | Pantalla nativa en **estilo ticket** (hora condensada; el pago sale como ticket de papel con borde dentado) + voz. Desde la v7 se usa **sin internet**: dice "Sin internet. Certo sigue leyendo tus Yapes" y cada 30 s prueba volver a la caja |
| `Prueba.kt` | objeto | Notificación de prueba (mismo camino que un Yape real, marcada como prueba). La usan el panel y el menú de la caja |
| `MainActivity.kt` | Activity | Con sesión abre la caja (`Caja`); con `ajustes` muestra el panel ("Volver a la caja", permisos, Este celular). Ingreso ("Correo registrado", "Regístrate" abre la caja web), estado de permisos, selector de modo, botón de alarmas, instrucciones Samsung/Xiaomi, autorreparación en `onResume` (si > 60 s sin señal, reactiva el componente y pide rebind) |

## Ficha del celular para soporte (`Info.kt`, desde v7)
Con la señal de vida, el lector manda una ficha: versión, modelo, Android, lugar (bolsillo/mostrador), permiso de leer notificaciones, ahorro de batería, alarmas, notificaciones de la app, si Yape está instalado, pagos y avisos en cola, último Yape leído (solo la hora), batería. Se manda **solo si algo cambió o cada 15 min** (≈ 100 envíos al día de ~400 bytes); el resto de señales siguen siendo `{}`. Es un JSON abierto: el Panel de soporte puede usar datos nuevos sin otra versión de la app. Para saber si Yape está instalado, el manifiesto declara `<queries>` solo para el paquete del Yape oficial.

## Sesión de la caja dentro de la app
Al ingresar, la app pide **dos sesiones** con el mismo correo: una para el lector (REST) y otra para la caja web, que se guarda en `webSesion` y se pone en el `localStorage` de la caja la primera vez. No se comparte la del lector: si la caja renovara el mismo token, Supabase anularía la sesión del lector. Quien ya tenía sesión de una versión anterior ingresa una vez en la caja dentro de la app.

## Huella del pago
Identificador único por negocio para no duplicar. Las notificaciones de prueba propias usan prefijo `prueba-`.

## Permisos
| Permiso | Para qué |
|---|---|
| Acceso a notificaciones | Leer Yape (Android 13+: antes "Permitir ajustes restringidos" en apps instaladas por enlace) |
| POST_NOTIFICATIONS | Aviso fijo de Guardia |
| REQUEST_IGNORE_BATTERY_OPTIMIZATIONS | Que Android no lo duerma |
| FOREGROUND_SERVICE (+ SPECIAL_USE) | Guardia |
| WAKE_LOCK | Despertar unos segundos |
| RECEIVE_BOOT_COMPLETED | Volver a arrancar al prender |
| SCHEDULE_EXACT_ALARM | Alarma exacta de 60 s |
| INTERNET | Supabase |

**Xiaomi/HyperOS:** Autoencendido activado, Ahorro de batería "Sin restricciones", candado en recientes (no siempre aparece). **Samsung:** "Apps que nunca se suspenden".

## Compilación y firma
- Solo en **GitHub Actions** (`.github/workflows/lector.yml`): push a `lector/**` **en `main`** → prueba de lectura de Yape (`pruebas-lector.yml`) → si pasa, `gradle assembleRelease` → release `lector-v<n>` con `certo-lector.apk`. En otras ramas no se publica nada; cambiar el workflow tampoco publica (para forzar: "Run workflow" sobre `main`).
- **Firma fija:** PKCS12 RSA 2048, alias `certo`, válida hasta 2054. Huella SHA-256 `72D6 8A17 EE66 D703 3EC6 9B8F 239D EAC5 2749 8307 9E88 F999 4D02 F376 B22B 09FA`. La llave está en los secretos `LECTOR_FIRMA` (base64) y `LECTOR_CLAVE` (24 caracteres). **Si se pierde la llave, las apps instaladas no se pueden actualizar encima** (habría que desinstalar). Respaldo: ver `08-accesos.md`.
- Gradle 8.9, Java 17. `isMinifyEnabled = false`.

## Historial de versiones
| Versión | Fecha | Cambios |
|---|---|---|
| v1 | 08/12 | Primera lectora (sin firma fija) |
| v3 | 09/12 | Firma fija verificada |
| v4 | 12/12 | Solo Yape oficial; montos con punto de miles |
| v5 | 12/12 | Guardia, Despertador, señal con cada notificación, autorreparación, Mostrador, modos, "Correo registrado" + "Regístrate" |
| v6 | 13/12 | Avisos de Yape no leídos → evento `no_leido` |
| v7 | 13/12 | La caja completa dentro de la app (Historial, Caja, Cierre); Yape al instante a la caja; voz de la app; Mostrador en estilo ticket para cuando no hay internet; ficha del celular para el Panel de soporte |
| v8 (publicada) | 15/12 | **Llave propia del lector**: después de ingresar pregunta "¿Este celular recibe los Yapes del negocio?". *Sí* → `lector_registrar` le da una llave (solo si la contraseña se escribió hace < 10 min) y los pagos y la señal van con ella (`lector_pago`, `lector_senal`). *No* → solo pantalla: muestra la caja, no lee Yapes, no da señal. Un solo lector por cuenta (si ya hay uno, la app muestra el mensaje de la base). Si el dueño lo quita desde la caja, deja de leer y pide volver a ingresar. Celulares que vienen de la v7 deben volver a ingresar. Colores grafito; aviso de batería sin nombres de marcas |
| v9 (publicada) | 15/12 | Mismo funcionamiento que la v8; solo cambia el texto "Menú, Lector de Yape" (un lector por cuenta) |
| v12 | 17/12 | **La voz sale del propio lector** (`Voz.kt`): dice cada Yape apenas lo lee, con la pantalla apagada o la app cerrada. Antes la voz solo salía si la caja estaba abierta en pantalla (desde la v7), por eso en modo bolsillo no sonaba. La caja y el Mostrador no repiten lo que el lector acaba de decir (8 s). Usa el volumen multimedia |
| v11 | 17/12 | **Logo de Certo** (C con check) como ícono adaptable de Android (`res/mipmap-anydpi-v26/ic_launcher.xml`, vectores en `res/drawable/`, con versión monocroma) y en la notificación (`ic_noti`). Reemplaza al robot de Android. Las páginas web usan `/icono.svg` y `/icono-180.png` |
| v10 | 16/12 | **El mismo celular recupera su lugar de lector** al cerrar sesión y volver a ingresar (bug del primer piloto). La app crea un identificador propio al instalarse (`Store.dispositivo`, archivo `certo_equipo`, no se borra al cerrar sesión ni entra en copias: `allowBackup=false`) y lo manda a `lector_registrar` |

## Llave del lector (v8)
`Store`: `rol` = `lector` o `pantalla`; `llave` y `lectorId` solo en lectores. `esLector()` = sesión + rol lector + llave: solo así funcionan `Lector`, `Guardia`, `Despertador` y `Trabajo`. Si la base responde "Lector no autorizado", se borra la llave (`lectorQuitado()`) y el panel ofrece "Volver a activar como lector". La caja web dentro de la app pregunta `CertoApp.rol()` y `CertoApp.lectorId()`.

## Limitaciones conocidas
- Avisos de Yape no reconocidos (desde la versión siguiente a la v5): se guardan en una cola (`avisos`) y se suben como evento `no_leido` con el texto; la caja los muestra en "Revisa estos eventos". **Falta el correo automático a soporte** (requiere un servicio de envío).
- Sin aviso "Hay una versión nueva".
- Ícono genérico de Android.
- Si el refresh token vence, hay que volver a ingresar.
