# 04 · App Certo Lector (Android)

- **Paquete:** `pe.sieteentregas.certo.lector` · minSdk 26 (Android 8) · targetSdk 34 · Kotlin, **sin librerías externas**; Supabase por REST (`HttpURLConnection`).
- **Versión:** `versionCode` = número de corrida de Actions; `versionName` = `1.0.<n>`. Última: **lector-v5 = 1.0.5** (12/12/2026).
- **Descarga fija:** https://github.com/7entregas/Certo-caja/releases/latest/download/certo-lector.apk

## Componentes (`lector/app/src/main/java/pe/sieteentregas/certo/lector/`)
| Archivo | Tipo | Responsabilidad |
|---|---|---|
| `Lector.kt` | NotificationListenerService | Recibe notificaciones. Solo Yape oficial (`com.bcp.innovacxion.yapeapp`) y pruebas propias (`certo_prueba`). Parsea, encola, guarda último pago, sube. Con **cualquier** notificación llama `Trabajo.enFondo(forzar=false)`. Ciclo de 30 s. Al conectarse inicia Guardia y Despertador |
| `Parser.kt` | objeto | Extrae monto, nombre, código, formato A/B. Montos: `1,250.50`, `25,5`, `1.000`, `1.250,50` |
| `Trabajo.kt` | objeto | `trabajar()`: sube la cola, llama `latido_lector`, crea evento `lector` si hubo hueco > 150 s. Sin `forzar`, máx. 1 vez cada 20 s |
| `Supa.kt` | objeto | REST: login, renovación de token (2 min antes de vencer), subir pago (201/409 = ok), latido, evento |
| `Store.kt` | objeto | SharedPreferences `certo`: sesión, negocio, cola, último pago, modo |
| `Guardia.kt` | Foreground service (specialUse) | Aviso fijo "Certo está protegiendo tus pagos". START_STICKY |
| `Despertador.kt` | BroadcastReceiver | Alarma cada 60 s (exacta si hay permiso "Alarmas y recordatorios"; si no, inexacta). Wakelock 25 s. También arranca con BOOT_COMPLETED y MY_PACKAGE_REPLACED |
| `Mostrador.kt` | Activity | Encima del bloqueo (`showWhenLocked`, `turnScreenOn`), pantalla prendida mientras carga. Nombre del negocio y hora; al llegar pago, monto grande 20 s + voz (TTS es-PE); pruebas en ámbar |
| `MainActivity.kt` | Activity | Ingreso ("Correo registrado", "Regístrate" abre la caja web), estado de permisos, selector de modo, botón de alarmas, instrucciones Samsung/Xiaomi, autorreparación en `onResume` (si > 60 s sin señal, reactiva el componente y pide rebind) |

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

## Limitaciones conocidas
- Avisos de Yape no reconocidos (desde la versión siguiente a la v5): se guardan en una cola (`avisos`) y se suben como evento `no_leido` con el texto; la caja los muestra en "Revisa estos eventos". **Falta el correo automático a soporte** (requiere un servicio de envío).
- Sin aviso "Hay una versión nueva".
- Ícono genérico de Android.
- Si el refresh token vence, hay que volver a ingresar.
