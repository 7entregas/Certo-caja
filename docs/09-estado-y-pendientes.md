# 09 · Estado y pendientes

*Corte: 15/12/2026 (Lima), noche. Redmi en v9 y llave cerrada (migración 013). Siguiente paso: probar "solo pantalla" y entregar a los pilotos.*

## Para retomar (en este orden)
1. ~~Redmi a la v9~~ ✅ 15/12: registrado como lector de Bodega de prueba (1.0.9); pago de prueba entró con llave y llegó a la caja.
2. **Probar "solo pantalla"** en otro celular Android: elegir "No, solo quiero ver la caja"; no debe leer Yapes ni pedir permisos. Probar también que un segundo "Sí" sea rechazado.
3. ~~Migración 013, cierre de la llave~~ ✅ 15/12: desde una pantalla solo entran pagos manuales o de prueba; un Yape falso o un `lector_id` inventado se rechazan (probado). `latido_lector` borrado: una app v7 deja de dar señal y debe actualizarse.
4. **Interruptores del dueño**, decididos solo desde el celular lector (función con llave): qué ven las demás pantallas (Historial, Caja del día). Proponer con diagrama antes de construir.
5. Primer piloto: Yape real con la v9. ✅ 16/12: primer piloto registrado con su propio correo y código (Motorola moto g23, v9). Pidió "Permitir ajustes restringidos" (resuelto con la ayuda de /app) y ya entró su **primer Yape real con llave**. ⏳ Seguir unos días: señal, voz y cierre.
   - 17/12 **bug: no sonaba la voz** con la pantalla apagada (la voz dependía de la caja abierta). ✅ v12: el lector habla solo. Debe actualizar a la v12.
   - 16/12 **bug encontrado**: su celular quedó sin señal desde las 22:44 del 15/12; al cerrar sesión y volver a ingresar, la base no dejó activar su mismo celular ("ya tiene un lector"). ✅ Arreglado: migración 014 + app v10. Él debe quitar una vez el lector en la caja (Menú, Lector de Yape) o hacerlo el agente, actualizar a la v10 y activar.
6. **Web única** (aprobada el 17/12, ver `10-decisiones.md`), en este orden: página que vende y menú → un solo ingreso que reparte → verificación en dos pasos del administrador → Consola Certo (luego borrar `soporte.html`). Prueba gratis de 15 días: definir con el autor cómo se activa y se corta.
   - 17/12: competencia revisada (VerifiPago: S/ 30 al mes, S/ 90 por 6 meses, S/ 150 al año, avisa por WhatsApp. Yapay: Estándar S/ 55 y Premium S/ 65 por 3 meses, voz y Google Sheets, prueba 7 días). ✅ 18/12: planes definidos (mensual S/ 14.90, 3 meses S/ 34.90, 6 meses S/ 64.90, 1 año S/ 119.90; ver `01-producto.md`).
   - 18/12: página que vende en borrador (celular del negocio, pantalla de la caja e iPhone del dueño sobre un mostrador; simulación de pago con voz; selector de planes). ✅ 18/12: aprobada por el autor (8.5/10) y publicada en la raíz (`index.html`). ✅ 18/12: **un solo ingreso que reparte**: todos entran por /caja/; si la cuenta no tiene negocio y la base de datos dice que es administrador (`es_soporte`), pasa a /consola/. En la app, el administrador ve un aviso y no entra. Un negocio que abre /consola/ vuelve a su caja. `soporte.html` ahora solo lleva a /consola/. Siguiente: verificación en dos pasos del administrador.
   - 18/12: **revisión de seguridad** antes del lanzamiento oficial (06/01/2027). Detalle en el PDF privado del autor (no va al repo hasta corregir). Hecho el 18/12: verificación en dos pasos de la Consola (Google Authenticator, la base de datos exige `aal2`, migración 016, aplicada y probada el 18/12: sin código rechaza, con código responde, otra cuenta no entra), cierre automático a los 30 min sin uso, librerías propias en `/lib/` (ya no se descargan de jsdelivr) y reglas de protección (CSP y no dejar meter la página en otra) en caja y Consola. ⏳ Autor: verificación en dos pasos en Gmail de Certo, Supabase y cuenta del dominio. ✅ 18/12: migración 017 (aplicada y probada): sin permisos sobrantes (TRUNCATE, TRIGGER, REFERENCES) y solo se guardan pagos entre S/ 0.10 y S/ 50 000 (el lector descarta en silencio los imposibles para no trabar su cola; la caja avisa en el pago manual). ⏳ Hasta el 06/01: registro abierto con correo confirmado, anti-robots (Cloudflare Turnstile) y contraseña mínima en el servidor; próxima app solo confía en certo.7entregas.pe.
   - 18/12: **Google**: mapa del sitio (`sitemap.xml`), `robots.txt`, ficha de datos (Organization, WebSite, SoftwareApplication con los 4 planes, FAQPage), dirección canónica, descripción corregida e imagen para compartir (`compartir.jpg`, 1200×630). La caja y la Consola llevan `noindex`. ⏳ Autor: registrar en Google Search Console (etiqueta de verificación) y mandar el mapa del sitio. ⏳ Guía "Cómo saber si un Yape es falso" (hasta el 31/12). ⏳ Perfil de empresa en Google, Bing y redes.
   - 18/12: **pilotos**: faltan 4 cuentas por activar. Mensajes de invitación listos como respuestas rápidas de WhatsApp Business (ver `07-operacion.md`, "Invitar pilotos por WhatsApp"). ⏳ Decidir si hay premio para los pilotos (por ejemplo, el primer mes gratis).
   - ✅ 18/12: el autor entró a la Consola con la cuenta administrador y activó Google Authenticator (factor verificado). ⏳ Pantalla "Crea tu contraseña nueva" para clientes (propuesta, sin aprobar).
   - ⏳ **Límite de 5 pantallas por cuenta**: construir. Acordado 18/12: el celular lector no cuenta; en la sexta, mostrar la lista para que el dueño cierre una. Construir después de publicar la página (requiere migración nueva).
7. **Plan gratis** (después del piloto): ver `01-producto.md`, "Plan gratis". Proponer con diagrama antes de construir.

## Ideas en conversación (18/12, nada decidido ni construido)
Se siguen pensando con el autor después de la fase de pruebas. No construir sin acordar.
- **Plan gratis**: solo la app en el celular con **modo mostrador** (monto y nombre en grande para mostrar al cliente). Yape ya dice los pagos en voz alta, así que la voz sola no basta. Sin historial ni nube: solo crear la cuenta toca Supabase.
- Cuenta del plan gratis con **celular y correo** (celular para escribir por WhatsApp; verificar por SMS cuesta, al inicio sin verificar) y casilla de permiso para escribirles (Ley 29733).
- **Anuncios solo después de los 15 días** de prueba, pequeños abajo, nunca encima de un pago. Pide estar en Play Store.
- Al terminar los 15 días, el cliente pasa al plan gratis en vez de perderlo todo.
- **Cartel para el mostrador** con QR ("Aquí verificamos cada Yape. Las capturas no valen."; Certo pequeño abajo). Razones para que el dueño lo pegue: lo protege de estafadores, su QR trae su código (cada negocio que se registra por su cartel le da un mes del plan de pago) y foto del cartel pegado = un mes sin anuncios. Con los pilotos, el autor lo lleva impreso en vinilo.
- Otras: número público de negocios en la página principal, datos sin nombres para la guía de Yapes falsos y para prensa.
- El autor quiere pensar más en grande: el objetivo, aunque no paguen, es que Certo sea conocido.
- **Restaurantes y delivery** (caso de una piloto invitada, menú del día por WhatsApp): toma pedidos en un celular y recibe Yapes en otro; valida a mano cada captura que le mandan por chat y le toma mucho tiempo; ya le llegaron capturas falsas. Su único "CRM" es WhatsApp (lo normal en negocios chicos). Ideas por niveles:
  1. Hoy: Certo Lector en el celular de Yape y la caja en el de pedidos ("el motorizado sale solo cuando el Yape aparece en Certo").
  2. Validar capturas en segundos: buscar el monto en la caja ("✓ Llegó" / "✗ No llegó") y marcar el Yape como **usado** (avisa si mandan la misma captura dos veces). Más adelante: compartir la captura a Certo y que la lea (nombre, monto y código de 3 números).
  3. **Certo Pedidos** (plan de pago más caro, producto estándar que cada negocio configura; no un CRM a medida por negocio): enlace con el menú del día, el cliente elige y paga, Certo une el Yape real con el pedido y lo marca Pagado sin capturas. Para unir pedido y pago, cuatro filtros: nombre + monto, código de 3 números que escribe el cliente, monto único si hay dos iguales esperando (S/ 24.10) y, si aún hay duda, preguntar al negocio con un toque. Regla: si no está seguro, pregunta; nunca adivina.
  - Por comprobar con Yapes reales de S/ 1: nombre completo o recortado en la notificación; si el código que ve quien paga es el mismo que llega; cómo llega un pago de Plin al número de Yape.
  - Otras billeteras: Plin al número de Yape entra como Yape (probar formato). Plin o bancos en su propia app: hoy Certo no los lee (solo confía en la app oficial de Yape); se agregaría banco por banco según lo que usen los pilotos. Efectivo y tarjeta: pago manual de la caja.
  - Validar con la piloto: ¿sus clientes pedirían por enlace o seguirían por chat? ¿cuánto pagaría por no revisar capturas?
  - Propuesta del autor (18/12): **captura obligatoria** subida a Certo; Certo lee banco, monto, nombre y código y la compara con los Yapes reales (al instante y con botón "Validar ahora"). Capturas de otros bancos: "Revisar a mano" hasta que Certo lea esa app. Aprender poco a poco el formato de cada banco (cambian con el tiempo): guardar solo las capturas que Certo no pudo leer, con permiso en los términos, borrando nombres y números, por tiempo corto; las demás se borran al validar. A futuro: Certo como experto en capturas falsas (guía, prensa).
  - Ajuste del 19/12: en hora punta no hay tiempo de revisar una por una. **Bandeja de capturas por validar**: se suben y quedan guardadas temporalmente como "Esperando"; Certo vuelve a comparar solo cada pocos minutos (el Yape puede llegar después de la captura) y al final del plazo marca ✅, ❌ o ⚠️ otro banco, con resumen y botón "Revisar todo". La imagen se borra al validarse o al vencer el plazo. Solo el delivery necesita respuesta inmediata (mirar la caja). Primera versión: botón "Revisar captura" en la caja; Certo nunca lee WhatsApp (la captura se comparte a Certo).

## Plan de lanzamiento (acordado el 15/12)
**Etapa 1: piloto (ahora, unas 2 semanas).** Redmi a la v9 → migración 013 (cierre de la llave; sin esto no se sale al público) → 5 negocios piloto con Yapes reales.

**Etapa 2: Play Store (en paralelo al piloto).**
| Qué | Quién |
|---|---|
| Cuenta de desarrollador **personal** (USD 25, una vez, con verificación de identidad). Nombre visible: **Certo**. Correo público: certo.soporte@gmail.com. Solo Perú | Autor |
| Antes de aceptar: revisar si Google mostrará el nombre legal o la dirección al público | Autor y agente |
| Prueba cerrada: **12 personas durante 14 días** (regla de Google para cuentas personales) | Autor consigue a las 12 |
| Adaptar la app: paquete AAB (hoy solo APK), aviso claro de que lee notificaciones, ficha de seguridad de datos, versión de Android que pida Google | Agente |
| Fotos y texto de la ficha de la tienda | Agente prepara, autor aprueba |
| Sin botón de pago dentro de la app: el plan de pago se vende en la web | Agente, al diseñar el plan gratis |

**Etapa 3: para empezar a cobrar.** Correo propio de Certo (SMTP) y confirmación de correo encendida · Supabase Pro (copias de seguridad) · borrado automático de pagos de más de 2 meses (pg_cron) · página pública en la raíz · revisión de un abogado de los términos.

**Más adelante:** formalizar una empresa (RUC 20, por ejemplo EIRL) y pasar la app a una cuenta de empresa de Google, para que no figure el nombre del autor. El RUC 10 es de persona natural: SUNAT y Google lo asocian a su nombre.

## Basura por borrar (cuando toque)
| Qué | Cuándo |
|---|---|
| `soporte.html` (solo lleva a /consola/ desde el 18/12) | Cuando nadie use la dirección antigua |
| Copias de revisión en claude.ai: "Comparación", "Certo caja, nuevo diseño (revisión)", resumen de privacidad | Cuando el autor ya no las necesite (las borra el agente si se lo pide) |
| PDF "Guía del piloto" del 9/12 y PDF de códigos sueltos | El autor: ya están en la guía del 15/12 |
| Fila de decisión del 15/12 "máx. 5 lectores" en `10-decisiones.md` | No se borra: es historial; la reemplaza la fila "Un solo lector por cuenta" |


## Avance
| Área | Estado |
|---|---|
| Base de datos | ✅ Tablas con RLS, funciones, cuentas con invitación, tiempo real, soporte (migraciones 001–009) |
| Caja web | ✅ https://certo.7entregas.pe/caja/ — ingreso (con ojo en la contraseña), caja, historial, caja del día (día y turnos), eventos, descarga CSV, reconexión, pruebas marcadas. Pantalla grande (laptop) con menú a la izquierda. La pantalla Caja nunca muestra totales |
| Diseño propio | ✅ 13/12: colores Certo (grafito) y Papel, último pago en grande, lista en rollo de ticket, letra Normal / Grande / Muy grande. El pago llega en su ticket |
| App lector | ✅ v11 (17/12): logo de Certo en el ícono y la notificación. v10 (16/12): el mismo celular recupera su lugar de lector. v9 (1.0.9) publicada el 15/12: llave propia del lector (v8), "¿Este celular recibe los Yapes?", un lector por cuenta, colores grafito. ✅ Instalada en el Redmi 13C (15/12) |
| Descarga de la app | ✅ https://certo.7entregas.pe/app |
| Dirección propia | ✅ certo.7entregas.pe con HTTPS; Supabase Auth apunta a `/caja/` |
| Panel de soporte | ✅ Base (migración 009) y cuenta administrador creada (contraseña solo en el PDF del autor). Desde el 18/12 vive en /consola/ (Consola Certo, se entra por el ingreso único; `soporte.html` lleva ahí); desde el 17/12 muestra Yapes de hoy, 7 días y desde el inicio (migración 015); ✅ 18/12: rediseño aprobado y publicado (frase del día arriba, "Atiende primero" con qué hacer, "Funcionando" en una línea por negocio, ficha al lado en computadora). ✅ Ingreso de la cuenta administrador probado por el autor |
| Pruebas reales | ✅ Yape real en Galaxy A51 (8–9/12, versiones anteriores). ✅ Bolsillo toda la noche en el Redmi (abajo). ⏳ Yape real con la v7: el Redmi no tiene Yape, se probará con el primer piloto |
| Firma fija | ✅ Desde v3 |

## Antes de entregar a los pilotos
| Tarea | Estado |
|---|---|
| Limpiar datos de prueba | ✅ 14/12: borrados pagos (63), eventos (169), cierres (12) y turnos (12) de Tienda de prueba y Bodega de prueba; las cuentas siguen para pruebas |
| Códigos de invitación para cada piloto (no se suben al repositorio) | ✅ 15/12: 5 códigos nuevos y más largos (`CERTO-XXXX-XXXX`) en PDF del autor; los 5 anteriores sin usar se borraron y ya no sirven |
| Guía de instalación y permisos | ✅ 14/12 en certo.7entregas.pe/app, sin nombres de marcas. ✅ v8 sin nombres de marcas |
| Ayuda | ✅ 14/12: WhatsApp 980 664 297 (número de Certo) y certo.soporte@gmail.com, en la caja y en /app |
| Privacidad y términos (Ley 29733 y D.S. 016-2024-JUS) | ✅ 15/12: página https://certo.7entregas.pe/privacidad/ en estilo de documento legal (hoja blanca, cláusulas numeradas), enlazada al pie del ingreso de la caja y de /app (términos + política; responsable: RUC 10742112760 con su domicilio fiscal de SUNAT, sin nombre por decisión del autor). Casilla "Acepto" obligatoria al crear cuenta; se guarda fecha y versión en los metadatos del usuario. Enlace en Menú → Privacidad y términos. ⏳ Opcional: inscribir el banco de datos ante la Autoridad y revisión de un abogado |
| Prueba de seguridad del ingreso y registro | ✅ 15/12 (ver abajo) |

## Prueba de seguridad (15/12)
| Hallazgo | Riesgo | Estado |
|---|---|---|
| Se podía crear cuenta por la API sin código de invitación | Alto | ✅ Migración 010: sin código no se crea |
| Funciones internas ejecutables sin sesión | Medio | ✅ Migración 010: permisos quitados |
| Códigos de invitación cortos | Medio | ✅ Reemplazados por `CERTO-XXXX-XXXX` |
| La caja podía mostrarse dentro de otra web (engaño de clics) | Bajo | ✅ La caja se niega a mostrarse dentro de otra web |
| Contraseña mínima de 8 solo se exige en la caja, no en Supabase | Medio | ✅ 15/12: Supabase exige 8 con letras y números; la caja avisa antes |
| Una pantalla con sesión abierta podría registrar pagos falsos (misma cuenta que el lector) | Medio-alto | ✅ 15/12: llave propia por lector (migración 011, app v8, "Lector de Yape" en la caja, uno por cuenta (012)). cierre aplicado (migración 013) |
| Revisado sin problema: nombres escapados (sin XSS), RLS por negocio, cambios limitados a columnas permitidas | — | ✅ |

## Siguiente construcción
| Tarea | Notas |
|---|---|
| Interruptores del dueño | "Mostrar Historial / Caja del día en otras pantallas" (Sí/No) desde su celular; si dice No, ninguna otra pantalla lo ve. Solo caja web + base de datos, sin otra versión de la app |
| Boleta de cierre para imprimir (idea F) | Ticket completo, para guardar en PDF o imprimir |
| Página pública en la raíz | Hoy la raíz solo lleva a la caja |

## Pruebas del lector (historial)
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
| 1 | ~~Prueba de bloqueo en el Redmi~~ ✅ 13/12 (bolsillo toda la noche) | — |
| 2 | Pantalla que se enciende con cada pago (tipo llamada). La caja dentro de la app ✅ v7; falta la boleta en estilo ticket | Alta |
| 3 | Aviso cuando llegue un Yape que no se pudo leer: ✅ evento `no_leido` en Supabase + caja. ⏳ Correo a certo.soporte@gmail.com (falta servicio de envío) | Alta, antes del piloto |
| 4 | Aviso "Hay una versión nueva" en la app | Media |
| 5–6 | Guía del piloto y limpiar datos de prueba: ver "Antes de entregar a los pilotos" | Antes del piloto |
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
| ~~Lector y pantallas comparten la misma cuenta~~ | — | ✅ 15/12: llave por lector (011–012) y cierre (013) |
| `caja/index.html` de ~1.080 líneas en un archivo | Mantenimiento | Separar en módulos cuando se rediseñe |
| ~~Sin pruebas automáticas del lector (Parser)~~ | — | ✅ 12/12: `tests/lector/` (18 casos, formatos A y B reales del 06/12) y `pruebas-lector.yml` en Actions |
| ~~`lector.yml` publicaba el APK con cualquier push a `lector/**` en cualquier rama~~ | — | ✅ 12/12: solo desde `main`, solo si cambia `lector/**` y solo si pasa la prueba de lectura |
| Avisos no reconocidos solo en el celular | — | ✅ Se suben como evento (12/12); falta el correo |
| Nombres reales en los pagos simulados de la caja (historial de git) | Bajo: ya no están en el archivo actual (12/12), siguen en commits viejos | Aceptado; reescribir el historial no vale el riesgo |
| Confirmación de correo apagada | Cuentas con correos falsos | SMTP propio antes de vender |
| Sin copias de seguridad (plan gratis) | Pérdida de datos | Plan Pro con ventas; mientras, el dueño descarga CSV |
