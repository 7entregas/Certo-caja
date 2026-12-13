-- 009 · Panel de soporte y datos del celular (aplicado el 13/12/2026)
-- 1) El latido del lector puede traer un "info" (versión de la app, modelo del celular, permisos, batería…).
--    Es un JSON abierto: si mañana el panel necesita otro dato, la app ya lo manda sin publicar otra versión.
--    Las apps v6 y anteriores siguen llamando sin datos ({}): solo actualizan la hora, como antes.
-- 2) Tabla soporte: quién puede ver el panel. Sin políticas: solo se llena desde el SQL Editor.
-- 3) resumen_soporte(): una fila por negocio, solo conteos y fechas. Nunca nombres ni montos de quien paga.

alter table public.negocios add column lector_info jsonb;

drop function public.latido_lector();

create function public.latido_lector(info jsonb default null)
returns void language sql security definer set search_path = public
as $$
  update negocios set lector_visto = now(),
    lector_info = case
      when info is null or length(info::text) > 2000 then lector_info
      else info || jsonb_build_object('recibido', now()) end
  where usuario_id = auth.uid()
$$;

revoke execute on function public.latido_lector(jsonb) from public, anon;
grant execute on function public.latido_lector(jsonb) to authenticated;

create table public.soporte (
  usuario_id uuid primary key references auth.users(id) on delete cascade,
  nota text,
  creado_en timestamptz not null default now()
);
alter table public.soporte enable row level security;

create function public.es_soporte()
returns boolean language sql stable security definer set search_path = public
as $$ select exists (select 1 from soporte where usuario_id = auth.uid()) $$;

create function public.resumen_soporte()
returns table (
  negocio_id uuid, nombre text, correo text, creado_en timestamptz,
  ultimo_ingreso timestamptz, configurado boolean, modo_cierre text,
  lector_visto timestamptz, lector_info jsonb,
  pagos_hoy bigint, ultimo_pago timestamptz,
  avisos_pendientes bigint, no_leidos_24h bigint, ultimo_cierre timestamptz
)
language plpgsql stable security definer set search_path = public
as $$
declare
  hoy timestamptz := date_trunc('day', now() at time zone 'America/Lima') at time zone 'America/Lima';
begin
  if not es_soporte() then
    raise exception 'Sin acceso';
  end if;
  return query
  select n.id, n.nombre, u.email::text, n.creado_en, u.last_sign_in_at,
    n.configurado, n.modo_cierre::text, n.lector_visto, n.lector_info,
    (select count(*) from pagos p where p.negocio_id = n.id
       and p.recibido_en >= hoy and not p.manual),
    (select max(p.recibido_en) from pagos p where p.negocio_id = n.id and not p.manual),
    (select count(*) from eventos e where e.negocio_id = n.id and not e.revisado),
    (select count(*) from eventos e where e.negocio_id = n.id and e.tipo = 'no_leido'
       and e.creado_en > now() - interval '24 hours'),
    (select max(c.hasta) from cierres c where c.negocio_id = n.id and not c.deshecho)
  from negocios n
  left join auth.users u on u.id = n.usuario_id
  order by n.creado_en;
end
$$;

revoke execute on function public.es_soporte() from public, anon;
revoke execute on function public.resumen_soporte() from public, anon;
grant execute on function public.es_soporte() to authenticated;
grant execute on function public.resumen_soporte() to authenticated;

-- Dar acceso al panel (desde el SQL Editor, con la cuenta de soporte ya creada):
-- insert into public.soporte (usuario_id, nota)
--   select id, 'Certo soporte' from auth.users where email = 'certo.soporte@gmail.com';
