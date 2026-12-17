-- 015 · El panel de soporte cuenta los Yapes de hoy, de 7 días y desde el inicio (17/12/2026)
-- Solo cantidades: ni montos ni nombres (Ley 29733). Los pagos de prueba y manuales no cuentan.
-- Riesgo: muy bajo; la función solo lee y sigue exigiendo es_soporte().

drop function if exists public.resumen_soporte();

create function public.resumen_soporte()
returns table(negocio_id uuid, nombre text, correo text, creado_en timestamptz, ultimo_ingreso timestamptz,
  configurado boolean, modo_cierre text, lector_visto timestamptz, lector_info jsonb,
  pagos_hoy bigint, yapes_7d bigint, yapes_total bigint, ultimo_pago timestamptz,
  avisos_pendientes bigint, no_leidos_24h bigint, ultimo_cierre timestamptz)
language plpgsql stable security definer set search_path = public as $$
declare
  hoy timestamptz := date_trunc('day', now() at time zone 'America/Lima') at time zone 'America/Lima';
begin
  if not es_soporte() then
    raise exception 'Sin acceso';
  end if;
  return query
  select n.id, n.nombre, u.email::text, n.creado_en, u.last_sign_in_at,
    n.configurado, n.modo_cierre::text, n.lector_visto, n.lector_info,
    y.hoy, y.d7, y.total, y.ultimo,
    (select count(*) from eventos e where e.negocio_id = n.id and not e.revisado),
    (select count(*) from eventos e where e.negocio_id = n.id and e.tipo = 'no_leido'
       and e.creado_en > now() - interval '24 hours'),
    (select max(c.hasta) from cierres c where c.negocio_id = n.id and not c.deshecho)
  from negocios n
  left join auth.users u on u.id = n.usuario_id
  cross join lateral (
    select count(*) filter (where p.recibido_en >= hoy) hoy,
           count(*) filter (where p.recibido_en >= hoy - interval '6 days') d7,
           count(*) total,
           max(p.recibido_en) ultimo
    from pagos p
    where p.negocio_id = n.id and not p.manual and p.huella like 'yape-%'
  ) y
  order by n.creado_en;
end $$;

revoke execute on function public.resumen_soporte() from public, anon;
grant execute on function public.resumen_soporte() to authenticated;
