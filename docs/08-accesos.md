# 08 · Accesos e inventario

> **Este repositorio es público.** Aquí se dice **qué existe y dónde está guardado**, nunca el valor de una contraseña, llave o código sin usar. Los valores los tiene el autor (y la parte privada está en el proyecto privado de Claude "Automatiza ventas con Certo", doc `claude/03-accesos-privado.md`).

## Servicios
| Servicio | Cuenta / identificador | Dónde está la clave | Quién accede |
|---|---|---|---|
| GitHub | usuario `7entregas` (sieteentregas@gmail.com), 2 pasos activado | Autor | Autor; el agente vía conexión GitHub de Claude |
| Repositorio | `github.com/7entregas/Certo-caja` (público) | — | — |
| GitHub Pages | `https://certo.7entregas.pe` (caja en `/caja/`) | — | Público |
| Dominio 7entregas.pe | Panel de la RCP (punto.pe): DNS de la RCP, registro `certo` CNAME → `7entregas.github.io` (13/12/2026). Vence el 29/11/2027 | Autor | Autor |
| Supabase | Organización "7 entregas" (gratis), proyecto "Certo", ref `tufpvltkahelkuqeavor`, São Paulo | Autor (inicio de sesión de Supabase) | Autor; el agente vía conector Supabase de Claude |
| Correo de Certo | certo.soporte@gmail.com | Autor | Autor |
| Cuenta administrador (Consola Certo) | Usuario de Supabase con el correo certo.soporte@gmail.com, en la tabla `soporte`, sin negocio. Se entra por https://certo.7entregas.pe → Ingresar (o /caja/) y pasa sola a https://certo.7entregas.pe/consola/ | Contraseña solo en el PDF del autor (nunca en el chat ni en el repo). Si se pierde: restablecerla desde Supabase → Authentication → Users | Autor |
| Correo base | sieteentregas@gmail.com (alias `+prueba`, `+prueba2`, `+prod1..5`) | Autor | Autor |
| Dominio | 7entregas.pe (vence 29/11/2027, sin DNS) | Autor (registrador) | Autor |
| Claude | Proyecto "Automatiza ventas con Certo" | Autor | Autor |

## Llaves y secretos
| Secreto | Para qué | Dónde vive | En el repo |
|---|---|---|---|
| Publishable key de Supabase | Cliente web y app | `caja/index.html`, `Supa.kt` | Sí (**pública por diseño**, protegida por RLS) |
| Secret key / service_role de Supabase | Acceso total a la base | Panel de Supabase → API Keys | **Nunca** (no se usa en Certo) |
| Llave de firma del APK (.p12) | Firmar actualizaciones | Secreto de GitHub `LECTOR_FIRMA` (base64) + respaldo PDF en OneDrive del autor | **Nunca** |
| Clave de la llave de firma | Abrir el .p12 | Secreto de GitHub `LECTOR_CLAVE` + respaldo del autor | **Nunca** |
| Contraseñas de cuentas de prueba/piloto | Ingresar a las cuentas `sieteentregas+...` | Autor | **Nunca** |
| Códigos de invitación sin usar | Crear cuentas | Tabla `invitaciones` (solo SQL Editor) + doc privado | **Nunca** |

Los secretos de Actions solo los puede cargar el autor (GitHub → Settings → Secrets and variables → Actions); el agente no puede escribirlos.

## Cuentas de negocio
| Negocio | Correo | Estado |
|---|---|---|
| Tienda de prueba | sieteentregas+prueba@gmail.com | Prueba |
| Bodega de prueba | sieteentregas+prueba2@gmail.com | Prueba; usada con el Redmi 13 |
| Piloto 1–5 | sieteentregas+prod1@gmail.com … +prod5@gmail.com | Código asignado, cuenta aún no creada |

## Teléfonos de prueba
| Equipo | Estado |
|---|---|
| Redmi 13 (HyperOS), del papá del autor, sin Yape | Lector v5 en Bodega de prueba. Pruebas de bloqueo pendientes |
| Galaxy A51 (novia del autor) | Ya no disponible. Ahí se comprobó Yape real con wifi cortado y pantalla apagada |
| Galaxy J7, Android 5.1.1 | No sirve de lector (minSdk 26); solo como pantalla web |
| iPhone del autor | Pantalla de caja, Supabase y GitHub |

## Conectores que necesita el agente
- **GitHub** con permiso de escritura sobre `7entregas/Certo-caja`.
- **Supabase** (conector oficial) con acceso al proyecto `tufpvltkahelkuqeavor`.
- Opcionales: Figma (diseño), Gmail (soporte en certo.soporte@gmail.com).
