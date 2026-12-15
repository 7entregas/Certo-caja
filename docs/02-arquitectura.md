# 02 · Arquitectura

*Decidida el 12/12/2026. Actualizar aquí cuando cambie una decisión (y registrarla en `10-decisiones.md`).*

## 1. Principio
**La app Android es la base; la nube es el extra.**
- **Base (en el celular, sin internet):** leer el Yape, mostrar el monto, decirlo con voz.
- **Extra (Supabase):** guardar cada pago una vez, repartirlo en vivo a otras pantallas, historial de 2 meses, cierre de caja, métricas, cuentas.

## 2. Vista general

```mermaid
flowchart LR
  Y[Servidores de Yape] -->|push de Google| A
  subgraph A[Celular del negocio]
    YA[App Yape] -->|notificación| L[Certo Lector]
    L --> M[Pantalla Mostrador + voz]
    L --> Q[(Cola local)]
  end
  Q -->|REST: insert pagos| S[(Supabase\nPostgres + Auth + Realtime)]
  L -->|REST: lector_senal (con llave) cada ~30-60 s| S
  S -->|Realtime: solo pagos| W[Pantalla de caja web\nGitHub Pages]
  W -->|REST cada 5 s: lector_visto| S
```

| Componente | Tecnología | Dónde vive |
|---|---|---|
| Certo Lector | Kotlin, sin librerías, `NotificationListenerService` | APK en GitHub Releases |
| Pantalla de caja | HTML+JS en un archivo, supabase-js 2.45.4 (CDN) | GitHub Pages `certo.7entregas.pe/caja/` (antes `7entregas.github.io/Certo-caja/`, que ahora redirige) |
| Backend | Supabase (Postgres, Auth, Realtime, RLS) | Proyecto `tufpvltkahelkuqeavor`, São Paulo, plan gratis |
| Compilación | GitHub Actions + firma fija | `.github/workflows/lector.yml` |

**Identidad:** un negocio = un usuario de Supabase Auth (correo + contraseña). El lector y todas las pantallas del negocio inician sesión con la misma cuenta. RLS asegura que cada cuenta solo vea lo suyo.

## 3. Camino de un pago
1. Alguien yapea. Yape avisa a **Google**, que mantiene una conexión con cada Android y **despierta el teléfono** aunque esté bloqueado.
2. Yape muestra su notificación; Android se la entrega a Certo Lector.
3. El lector acepta **solo el paquete oficial** `com.bcp.innovacxion.yapeapp` (y sus propias notificaciones de prueba). Lee monto, nombre y código (`Parser.kt`).
4. Calcula una **huella** única, guarda el pago en la **cola local** (sobrevive reinicios) y lo muestra en Mostrador con voz.
5. Sube el pago a `pagos` por REST. Huella única `(negocio_id, huella)` → nunca duplicados; un 409 cuenta como éxito. Sin internet, queda en la cola.
6. Supabase lo reenvía **en vivo** a las pantallas web.

**Tiempos medidos (pruebas reales 8-9/12):** celular → Supabase 0.4–1.5 s (máx. 5.9 s con mala señal); + < 0.5 s hasta la pantalla. El pago se ve **al instante** en el celular y en **1–2 s** en otra pantalla.

## 4. Señal de vida ("sigo aquí")
Sirve para que la caja sepa si el lector sigue vivo. **No retrasa los pagos**: es un vigilante aparte.

```mermaid
flowchart TD
  A[Alarma Despertador cada 60 s] --> T[Trabajo.trabajar]
  N[Cualquier notificación que llegue] -->|máx 1 cada 20 s| T
  C[Ciclo de 30 s con CPU despierta] --> T
  O[Abrir la app: autorreparación] --> T
  T --> U[Subir cola de pagos]
  T --> R[RPC lector_senal con llave -> negocios.lector_visto = now]
  R -->|si hubo hueco > 150 s| E[evento 'lector' desde-hasta]
  W[Caja web: consulta cada 5 s] --> V{Antigüedad de lector_visto}
  V -->|< 90 s| G[Verde]
  V -->|90 s - 5 min| AM[Ámbar 'Lector en reposo', sin sonido]
  V -->|> 5 min| RO[Rojo con voz]
```

- La señal va por **consulta normal** (ilimitada), no por mensajes en vivo.
- La caja **pregunta** cada 5 s solo `lector_visto`; los ajustes completos cada 60 s.
- **Problema (Redmi 13, HyperOS):** con la pantalla apagada el procesador duerme y los temporizadores se detienen. Comprobado: cualquier notificación despierta el teléfono y el lector trabaja; por eso los **pagos sí llegan** aunque el teléfono duerma. lector-v5 agrega aviso fijo + alarma de 60 s para que la señal siga. **Pendiente medir en el Redmi** (`09-estado-y-pendientes.md`).
- Umbrales 90 s / 5 min: provisionales, a calibrar con datos.

## 5. Modos del lector
| Modo | Para quién | Cómo trabaja |
|---|---|---|
| **Mostrador** | Celular fijo junto a la caja, cargando | Pantalla `Mostrador` encima del bloqueo, prendida mientras carga; monto grande 20 s + voz |
| **Bolsillo** | Dueño que lleva el celular | Servicio `Guardia` con aviso fijo "Certo está protegiendo tus pagos" + alarma `Despertador` + señal con cada notificación. Forzar al 100 % no es posible: el fabricante tiene la última palabra |

Siguiente versión (por diseñar): con cada pago la **pantalla se enciende sola** como una llamada (full-screen intent), en ambos modos.

## 6. Análisis por tipo de negocio
| Negocio | Dónde está el Yape | Riesgo | Solución |
|---|---|---|---|
| Bodega / minimarket | Mostrador, cargando | Bajo | Modo mostrador |
| Puesto de mercado | Bolsillo / mandil | Medio | Modo bolsillo |
| Restaurante con tablet | Celular del dueño en el bolsillo | **Alto** (confían en otra pantalla) | Celular en mostrador o, después, push |
| Chofer con Yape en casa | Lejos | **Alto** | Push (Firebase) en el celular del chofer |
| Emprendedor / delivery | Su propio celular | Bajo | Modo bolsillo |

## 7. Push (Firebase Cloud Messaging) — después
Solo hace falta para un **segundo celular lejano** que deba sonar con la app cerrada (modo chofer / pantalla del dueño). El lector no lo necesita. Se retoma al construir el modo chofer.

## 8. Sin internet
- Celular lector sin internet → Yape tampoco notifica; al volver, el pago entra en la cola, sube, y la web lo marca **"con retraso"**; el cierre muestra "Lector sin señal".
- Pantalla web sin internet → rojo "Sin conexión"; al volver busca los pagos perdidos.
- Lo único que Certo no resuelve: que Yape no notifique. Para eso está la alerta roja (revisar Yape a mano).

## 9. Seguridad
- RLS en todas las tablas: cada negocio ve y escribe solo lo suyo (`03-base-de-datos.md`).
- Solo Yape oficial; pagos de prueba (huella `prueba-`) marcados "No es un pago real" y fuera de totales.
- Pagos manuales (huella `manual-`, `manual=true`) quedan marcados "agregado a mano".
- Hora: la del teléfono (decisión del autor).
- APK con **firma fija**: las actualizaciones se instalan encima.
- **Riesgo conocido:** la misma cuenta sirve para lector y pantallas, así que una pantalla con sesión podría insertar un pago por REST. Mitigación futura: rol separado para el lector (ver deuda técnica en `09`).

## 10. Límites y costos (Supabase)
- **Plan gratis:** 200 conexiones en vivo simultáneas, 2 M mensajes en vivo/mes (solo pagos), consultas ilimitadas, **5 GB de tráfico/mes** (el límite real).
- **Consumo estimado:** lector ≈ 40 MB/mes; pantalla de caja 12 h/día ≈ 100 MB/mes → ≈ 140 MB por negocio → **≈ 35 negocios** en plan gratis.
- **Plan Pro:** USD 25/mes, 250 GB → **más de 1,500 negocios**. 35 negocios × S/ 14.90 ≈ S/ 520/mes.
- Ahorros posibles: caja consulta cada 10 s; sin señal de vida mientras Mostrador está en pantalla.
- GitHub (Pages, releases) no limita nada de esto.
