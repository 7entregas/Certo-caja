# 10 · Registro de decisiones

*Cada fila: fecha, decisión y motivo. Lo nuevo va arriba.*

| Fecha | Decisión | Motivo |
|---|---|---|
| 18/12/2026 | **Planes:** mensual S/ 14.90, 3 meses S/ 34.90, 6 meses S/ 64.90, 1 año S/ 119.90 (≈ S/ 9.99 al mes). Todos con lo mismo y 15 días gratis | Ser más baratos que Yapay y VerifiPago en cada plazo; el anual adelanta ingresos y fideliza |
| 18/12/2026 | **Hasta 5 pantallas por cuenta**; el celular lector **no cuenta**. Al abrir una sexta, se muestra la lista de las 5 y el dueño elige cuál cerrar (no se saca sola a la más antigua) | Decisión del autor; sacar sola una pantalla podría apagar la del cajero en hora punta |
| 18/12/2026 | La página que vende será la **página principal**; "Ingresar" arriba a la derecha (también en celular, junto al menú) y al final. La tele es **opcional**: Certo funciona solo con el celular del negocio | Pedido del autor; la página daba a entender que hacía falta una tele |
| 18/12/2026 | Spline (3D) **no** se usa en la página por ahora | Plan gratis con 20 acciones al día, posible marca de agua, página más pesada con datos móviles y pantallas fijas en vez de la caja real |
| 17/12/2026 | **Web única** en certo.7entregas.pe: página que vende (frase principal "Si no apareció en Certo, no llegó."), menú Cómo funciona · Precios · Descargar app · Ayuda · Ingresar. Un solo ingreso: negocio → Caja, administrador → **Consola Certo** (reemplaza `soporte.html`), con **verificación en dos pasos** (Google Authenticator), cierre a los 30 min y registro de entradas. En Precios: **prueba gratis 15 días**, luego S/ 14.90. "Ayuda" es solo para clientes. /caja/ y /app no cambian | Propuesta aprobada por el autor (https://claude.ai/artifact/GFb3tHLpSJCrP8rBtADyXn). El rol lo decide la base de datos, no la página |
| 17/12/2026 | **Logo de Certo**: C azul oscuro (#14233B) con check azul (#3468C6) sobre fondo claro (#EEF2F6), del autor. Se usa en la app, la notificación y las páginas web | El robot de Android se veía poco serio |
| 17/12/2026 | Facturación electrónica (boletas y facturas) es **posible con un proveedor autorizado por SUNAT** (PSE/OSE), como plan más caro y después del lanzamiento, empezando por boletas. Certo no reemplaza el cobro con tarjeta del POS | Consulta del autor; primero el piloto y la Play Store |
| 16/12/2026 | El **mismo celular** recupera su lugar de lector al volver a ingresar, reconocido por un identificador propio de la app (no por el modelo) | Bug del primer piloto: cerrar sesión lo dejaba sin lector. El modelo no sirve: dos celulares iguales se confundirían |
| 15/12/2026 | **Plan de lanzamiento** en 3 etapas (piloto → Play Store en paralelo → lo necesario para cobrar). Play Store con **cuenta personal**, nombre visible **Certo**, solo Perú; empresa (RUC 20) cuando haya ventas. El plan de pago se vende **en la web**, no dentro de la app | Empezar rápido y barato. El RUC 10 no oculta el nombre del autor; solo una empresa lo hace. Google exige su propio cobro para pagos dentro de la app |
| 15/12/2026 | La marca es **Certo** en todo (tienda, textos, cobros). "7entregas" solo aparece en el dominio | Decisión del autor |
| 15/12/2026 | Idea de **plan gratis** (solo voz, registro abierto, lo de pago oculto y con candado en la base), a construir después del piloto. Ver `01-producto.md` | Enganchar negocios sin costo de servidor y venderles el plan de pago |
| 15/12/2026 | **Un solo lector por cuenta**: cada celular con Yape es una caja aparte; un negocio con dos Yapes usa dos cuentas. Cambiar de celular = quitar el lector en la caja y activar el nuevo. Los demás celulares solo ven la caja, y más adelante verán solo lo que el lector (el dueño) permita | Cada cierre cuadra con un solo Yape; nadie le quita el lector al dueño por accidente |
| 15/12/2026 | **Cada lector con su llave**. Al ingresar a la app se pregunta "¿Este celular recibe los Yapes?": Sí = lector con llave; No = solo pantalla. Varios lectores por negocio (máx. 5), aviso de lector nuevo y botón Quitar en la caja | Que una pantalla abierta no pueda meter Yapes falsos, sin que otro celular (familiar, cajero) le quite el lector al dueño. Se descartó validar por número de teléfono (SMS con costo y no prueba que el celular tenga el Yape del negocio) |
| 15/12/2026 | Textos con la **letra del teléfono** (como WhatsApp) en vez de Geologica; montos, hora y tickets siguen en Sofia Sans Extra Condensed | Se siente conocida y carga más rápido; los números mantienen la cara propia de Certo |
| 15/12/2026 | Sin código de invitación **no se crea ninguna cuenta**, ni por la API; códigos largos `CERTO-XXXX-XXXX` entregados solo en PDF. Para el piloto se mantiene el código (no registro libre tipo WhatsApp) | Prueba de seguridad: se podía crear cuenta sin código. El código controla quién entra mientras dura el piloto |
| 15/12/2026 | Términos y privacidad en una página discreta (`/privacidad/`) con casilla "Acepto" al crear la cuenta; el responsable figura **solo con el RUC** y el domicilio fiscal de SUNAT, sin el nombre | Así lo hacen las empresas grandes; el autor no quiere su nombre visible. Riesgo aceptado: la ley pide identidad del responsable (el RUC la permite consultar) |
| 13/12/2026 | Caja con **estilo propio**: grafito + papel de ticket en vez de azul marino con naranja; el último pago manda sobre la hora; lista de pagos como rollo de ticket; letra Muy grande. El pago sigue llegando en su ticket, **no a pantalla completa** | Comparación con pantallas de cobro conocidas: se veía genérica ("hecha por IA"); el autor prefirió el ticket a la pantalla completa |
| 13/12/2026 | La pantalla **Caja nunca muestra totales** (puede estar de cara al público); los totales solo en Caja del día. En pantalla grande, menú a la izquierda y dos columnas | Privacidad del negocio frente a sus clientes |
| 13/12/2026 | El dueño decide con un interruptor si las otras pantallas muestran Historial y Caja del día (uno por pantalla, no por aparato) | Más simple que configurar cada aparato |
| 13/12/2026 | Dirección **certo.7entregas.pe** (subdominio del dominio que el autor ya tenía, DNS de la RCP). Página pública en la raíz; caja en `/caja/` | Verse serio sin comprar otro dominio; cambiarlo antes de publicar la v7 evita otra versión de la app |
| 13/12/2026 | **Panel de soporte** propio (`soporte.html`) con acceso por la tabla `soporte`. La app manda una **ficha abierta** (JSON) con la señal de vida, para que el panel pueda crecer sin publicar otra versión de la app | Controlar a todos los clientes desde el iPhone sin doble trabajo (condición del autor); solo conteos y fechas, nunca datos de quien paga |
| 13/12/2026 | La app muestra **la caja web dentro** (WebView) en vez de rehacer las pantallas en Android; el Yape leído pasa a la caja al instante por un puente y la voz la pone la app; sin internet, Mostrador nativo | Una sola caja que mejora en todos lados a la vez; días en vez de semanas; lo que no necesita internet sigue en la app |
| 13/12/2026 | Precio **S/ 14.90 al mes, precio final**. El autor factura en el **Nuevo RUS**: boleta electrónica "Operación no afecta a IGV", sin IGV. Tope Nuevo RUS: S/ 8,000 al mes ≈ 536 suscripciones | Ingresos pequeños al inicio (asesoría del autor); S/ 14.90 contra S/ 19.90 de la competencia se entiende solo |
| 13/12/2026 | App del celular con **3 pestañas como la caja** (Historial, Caja, Cierre); lo del lector va arriba ("Leyendo Yape" + franja roja si falla) y en el menú (Este celular, Permisos), con asistente de permisos la primera vez | Lo diario siempre a la vista; lo técnico solo cuando hace falta; una sola forma de usar Certo |
| 12/12/2026 | Identidad **ticket**: números condensados, cada pago sale como ticket de papel, sin sello; Cierre con avisos y cierres anteriores en una línea (los anteriores en hoja desde abajo); menú en grupos Cada día, Tu negocio, Pantalla, Ayuda, Cuenta | El autor sentía que la app parecía hecha por IA; el ticket es propio del mostrador y el Cierre queda limpio |
| 12/12/2026 | Yapes no leídos se registran como evento `no_leido` (con texto) y se revisan en el cierre | Que un cambio de Yape no haga perder pagos en silencio; el negocio y soporte lo ven |
| 12/12/2026 | La app Certo Lector usa la **misma estructura que la caja** (prototipo v14: Historial, Caja, Cierre, estado arriba, menú) y solo agrega lo propio del lector: estado "Leyendo Yape", Este celular (mostrador/bolsillo), Permisos, pantalla que se enciende sola. Prototipo: https://claude.ai/artifact/371pkwrjZmEmvzM2JW5LeJ (pendiente de aprobación). Se descartó un primer boceto con estructura distinta | Una sola forma de usar Certo en todos los aparatos; el diseño ya trabajado manda |
| 12/12/2026 | El APK se publica solo desde `main` y solo si pasa la prueba de lectura de Yape | Que un cambio a medias nunca llegue al enlace de descarga de los negocios |
| 12/12/2026 | Prueba de lectura de Yape en `tests/lector/`, fuera de `lector/` | Cambiar `lector/` publica un APK nuevo; la prueba no debe sacar versiones |
| 12/12/2026 | Documentación de ingeniería en el repo (`CLAUDE.md` + `docs/`) para trabajar con un agente en Claude Code | Que el proyecto no dependa de la memoria de un chat |
| 12/12 | Modos **Mostrador** y **Bolsillo** en el lector; Guardia + alarma de 60 s + señal con cada notificación | En el Redmi 13 la señal de vida se detenía con el teléfono bloqueado |
| 12/12 | Caja: "Lector en reposo" (ámbar, sin sonido) de 90 s a 5 min; rojo con voz desde 5 min | Evitar alarmas falsas; los pagos llegan igual porque Yape despierta el teléfono |
| 12/12 | Push (Firebase) queda para el modo chofer | Solo hace falta para un segundo celular lejano; agrega complejidad |
| 12/12 | **La app es la base, la nube el extra** | Funcionar sin internet como la competencia (todo en el APK) y gastar poca batería |
| 12/12 | Señal de vida por consulta (no por mensajes en vivo) | Los mensajes en vivo tienen tope; las consultas no |
| 12/12 | Pagos de prueba marcados y fuera de totales | Una prueba se anunciaba como pago real |
| 12/12 | Solo el paquete oficial de Yape | Evitar apps truchas con "yape" en el nombre |
| 12/12 | Hora del pago = la del teléfono | Lo más simple (decisión del autor) |
| 12/12 | Si Yape cambia sus textos, avisar a soporte | Corregir rápido |
| 12/12 | Soporte: WhatsApp → llamada → visita | Clientes no técnicos |
| 12/12 | Responsable de privacidad: "Certo" + certo.soporte@gmail.com, sin nombre del autor | Decisión del autor hasta formalizar |
| 12/12 | Cuentas de prueba/piloto con correos del autor; él conoce sus contraseñas | Las maneja él durante el piloto |
| 12/12 | Una sola Redirect URL exacta en Supabase, sin comodines | Seguridad |
| 09/12 | Piloto con instalación directa por enlace; Play Store en paralelo con cuenta personal | Rapidez; empresa (EIRL + D-U-N-S) descartada por ahora |
| 09/12 | Firma fija del APK guardada en secretos de GitHub | Actualizar sin desinstalar |
| 08/12 | Cuentas nuevas con código de invitación (disparador) | Controlar quién entra en el piloto |
| 08/12 | "Confirm email" apagado durante el piloto | El correo gratuito de Supabase no llega a terceros |
| 08/12 | Diseño de la caja (ver `06-diseno.md`); letra Geologica; 4 temas | Verse profesional 8 h sin cansar |
| 08/12 | Historial y cierre sin clave en los aparatos del negocio | Rapidez en el mostrador |
| 08/12 | Cierre por día o por turnos, con eventos a revisar | Reemplazar el cuaderno |
| 07/12 | Un negocio = un usuario de Supabase; RLS por negocio | Simple y seguro |
| 07/12 | Solo Yape; lector Android; cualquier aparato como pantalla | Alcance de la versión 1 |
| 07/12 | Ventana de datos de 2 meses; el dueño descarga CSV/Excel | Costo bajo y privacidad |
