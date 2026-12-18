# 03 · Base de datos (Supabase)

*Verificado contra la base real el 12/12/2026. Proyecto `tufpvltkahelkuqeavor` (São Paulo, plan gratis). Historial de cambios en `../supabase/migraciones/`.*

## Modelo
```mermaid
erDiagram
  AUTH_USERS ||--|| NEGOCIOS : "1 usuario = 1 negocio"
  NEGOCIOS ||--o{ PAGOS : tiene
  NEGOCIOS ||--o{ TURNOS : tiene
  NEGOCIOS ||--o{ CIERRES : tiene
  NEGOCIOS ||--o{ EVENTOS : tiene
  TURNOS ||--o{ PAGOS : "turno_id"
  TURNOS ||--o{ CIERRES : "turno_id"
  PAGOS ||--o{ EVENTOS : "pago_id (retraso)"
  AUTH_USERS ||--o| INVITACIONES : "usado_por"
```

## Tablas

### negocios
| Columna | Tipo | Notas |
|---|---|---|
| id | uuid PK | |
| nombre | text | |
| usuario_id | uuid único → auth.users (cascade) | |
| creado_en | timestamptz | |
| tema | text, def. 'azul' | azul (se ve como "Certo"), verde, fucsia, claro (se ve como "Papel") |
| modo_cierre | text 'dia'/'turnos' | |
| cajeros | text[] | |
| configurado | bool | pasó por "Configura tu caja" |
| modo_hoy, modo_hoy_fecha | text, date | cambio solo por hoy |
| lector_visto | timestamptz | señal de vida (la pone el servidor) |
| lector_info | jsonb | "Ficha" del celular que manda el lector (desde v7, migración 009): versión, modelo, Android, lugar, permisos, batería, pagos en cola, último Yape leído. JSON abierto: datos nuevos sin cambiar la base. Nunca nombres ni montos |

### pagos
| Columna | Tipo | Notas |
|---|---|---|
| id | uuid PK | |
| negocio_id | uuid → negocios (cascade) | |
| monto | numeric(10,2) > 0 | |
| nombre, codigo | text | código = 3 dígitos de seguridad (formato A) |
| formato | 'A' / 'B' | A: Yape a Yape con código; B: desde otra billetera |
| recibido_en | timestamptz | hora del teléfono |
| creado_en | timestamptz | hora del servidor (diferencia = retraso) |
| huella | text, único con negocio_id | prefijos: `prueba-`, `manual-`; el resto, del lector |
| texto_original | text | |
| turno_id | uuid → turnos (set null) | |
| manual, revisado, revisado_por | | |

### turnos
id, negocio_id, cajero, caja_inicial, abierto_en, cerrado_en, auto (cerrado a medianoche), salidas jsonb `[{motivo, monto, origen:'efectivo'|'yape', hora}]`.

### cierres
id, negocio_id, turno_id, cajero, desde, hasta, digital, pagos, caja_inicial, efectivo_contado, salidas, efectivo_vendido, total, notas jsonb, deshecho, creado_en.

### eventos
id, negocio_id, tipo (`lector` | `retraso` | `pantalla` | `no_leido`), desde, hasta, pago_id → pagos (cascade), detalle (texto del aviso no leído, ≤ 500), revisado, revisado_por, creado_en. `no_leido`: aviso del Yape oficial con "S/" que el lector no pudo leer (migración 005).

### lectores (migración 011, 15/12)
id, negocio_id, llave_hash (sha256 de la llave; la app guarda la llave, la base solo su huella), modelo, creado_en, visto_en, dispositivo_hash (sha256 del identificador del celular, desde la v10; las pantallas no lo ven). La app la ve con `select` de todo menos `llave_hash`; el dueño puede borrar (Quitar). Solo se crean con `lector_registrar`. `pagos.lector_id` dice qué lector guardó cada pago. Evento nuevo: `lector_nuevo`.

### soporte
usuario_id PK → auth.users (cascade), nota, creado_en. Quién puede ver el Panel de soporte. **Sin políticas**: se llena solo desde el SQL Editor (migración 009).

### invitaciones
codigo PK, nota, usado_por → auth.users, usado_en, creado_en. **Sin políticas**: solo se lee desde el SQL Editor.

## Seguridad (RLS activado en todas)
| Tabla | Política | Permiso |
|---|---|---|
| negocios | ver mi negocio | SELECT si `usuario_id = auth.uid()` |
| negocios | cambiar mi negocio | UPDATE de tema, modo_cierre, cajeros, configurado, modo_hoy, modo_hoy_fecha |
| pagos | ver mis pagos / registrar pagos manuales o de prueba | SELECT del propio negocio. INSERT solo `manual-%` con `manual = true` o `prueba-%`, siempre sin `lector_id` (migración 013). Los pagos reales entran solo por `lector_pago` con la llave |
| pagos | revisar mis pagos | UPDATE solo de revisado, revisado_por |
| turnos, cierres, eventos | mis … | SELECT, INSERT, UPDATE del propio negocio (sin DELETE por permisos) |
| invitaciones, soporte | — | nadie desde la app |

## Funciones (todas `security definer`, `search_path = public`)
| Función | Qué hace |
|---|---|
| `mi_negocio()` | id del negocio del usuario actual (usado por las políticas) |
| `es_soporte()` | true si el usuario actual está en la tabla `soporte` |
| `resumen_soporte()` | Desde la migración 016 (18/12) exige la verificación en dos pasos: si la sesión no es `aal2`, error "Falta la verificación en dos pasos". Para la Consola Certo: una fila por negocio con nombre, correo, último ingreso, ficha del lector, Yapes de hoy, de 7 días y desde el inicio (solo conteos de huella `yape-%`; sin pruebas ni manuales, migración 015), último Yape, avisos sin revisar, Yapes no leídos en 24 h, último cierre. Si no es soporte: error "Sin acceso". Nunca devuelve nombres de quien paga ni montos |
| `nuevo_negocio()` | Disparador `al_crear_usuario` en auth.users: valida el código de invitación de los metadatos, lo marca usado y crea el negocio (nombre ≤ 80 letras). **Sin código → no deja crear la cuenta** (migración 010), salvo cuentas hechas a mano por SQL con `raw_app_meta_data` `{"creado_a_mano":true}`. Nadie de la app puede llamarla directamente |
| `lector_registrar(modelo, dispositivo)` | Crea un lector con llave al azar y la devuelve una sola vez. Solo si la contraseña se escribió hace < 10 min (`amr` del token). **Uno por negocio** (migración 012, índice único): si ya hay uno, responde que lo quiten primero en la caja, **salvo que sea el mismo celular** (mismo `dispositivo`, migración 014): entonces le da una llave nueva y la anterior deja de valer, sin evento. Deja evento `lector_nuevo` solo al crear |
| `lector_pago(llave, pago jsonb)` | Guarda un pago leído (huella `yape-` o `prueba-`), sin duplicar. Error "Lector no autorizado" si la llave no vale. Desde la migración 017 descarta en silencio montos fuera de S/ 0.10–50 000, ilegibles o con formato desconocido (sin error, para no trabar la cola del celular) |
| `lector_senal(llave, info)` | Señal de vida del lector v8 (reemplaza a `latido_lector`) |
| `rls_auto_enable()` | Función de Supabase (no la creamos nosotros). Sin permiso para anon ni authenticated (migración 010) |

Permisos (migración 010, 15/12): `anon` (sin sesión) no puede ejecutar ninguna función. `authenticated` solo puede `mi_negocio`, `es_soporte`, `resumen_soporte` y las funciones del lector (`lector_registrar`, `lector_pago`, `lector_senal`). `latido_lector` se borró en la migración 013. Migración 017 (18/12): `anon` y `authenticated` ya no tienen TRUNCATE, TRIGGER ni REFERENCES en ninguna tabla (tampoco en tablas futuras), y la tabla `pagos` tiene la regla `pagos_monto_rango` (entre S/ 0.10 y S/ 50 000).

## Tiempo real (publicación `supabase_realtime`)
Tablas: pagos, turnos, cierres, eventos. `negocios` se quitó el 12/12 (migración 006): la señal del lector va por consulta y nadie escuchaba esos mensajes.

## Índices
`pagos (negocio_id, huella)` único; `pagos_negocio_fecha (negocio_id, recibido_en desc)`; únicos de negocios.usuario_id y PK.

## Ajustes de Auth (panel, no SQL)
- Contraseña: mínimo 8, con letras y números ("Letters and digits"), puesto el 15/12/2026; la caja avisa lo mismo antes de enviar.
- Sign up permitido; **"Confirm email" apagado** (piloto; el correo gratuito de Supabase solo llega al equipo). Para vender: SMTP propio.
- URL Configuration: Site URL y una sola Redirect URL exacta = `https://certo.7entregas.pe/caja/` (cambiadas el 13/12/2026; antes `https://7entregas.github.io/Certo-caja/`).

## Datos actuales
(15/12) 2 negocios de prueba sin pagos (limpiados el 14/12). Invitaciones: 1 usada y 5 nuevas sin usar con formato `CERTO-XXXX-XXXX` (los códigos viven solo en el PDF del autor).


Las migraciones 007 y 008 crearon y luego borraron un registro temporal de señales (`latidos_log`) para medir la noche del 12→13/12. Hoy no existe.
