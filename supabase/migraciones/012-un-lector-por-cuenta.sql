-- 012 · Un solo lector por cuenta, 15/12/2026
-- Decisión del autor: cada celular con Yape es una caja aparte. Si un negocio tiene dos Yapes,
-- son dos cuentas. Un segundo celular que elige "Sí, aquí llegan los Yapes" recibe un mensaje
-- (la app v8 lo muestra tal cual) y no se le da llave. Para cambiar de celular, el dueño quita
-- el lector anterior en la caja (Menú, Lector de Yape).
-- Riesgo: ninguno; hoy no hay lectores registrados.

create or replace function public.lector_registrar(modelo text default null)
returns jsonb language plpgsql security definer set search_path = public as $$
declare
  neg uuid := public.mi_negocio();
  hace bigint;
  llave text;
  nuevo uuid;
  actual text;
  m text := left(coalesce(nullif(trim(modelo), ''), 'Celular Android'), 60);
begin
  if neg is null then raise exception 'Esta cuenta no tiene negocio'; end if;
  select max((x->>'timestamp')::bigint) into hace
    from jsonb_array_elements(coalesce(auth.jwt()->'amr', '[]'::jsonb)) x
    where x->>'method' = 'password';
  if hace is null or hace < extract(epoch from now())::bigint - 600 then
    raise exception 'Vuelve a ingresar con la contraseña para activar el lector';
  end if;
  perform pg_advisory_xact_lock(hashtext(neg::text));
  select coalesce(l.modelo, 'otro celular') into actual from lectores l where l.negocio_id = neg limit 1;
  if actual is not null then
    raise exception 'Esta cuenta ya tiene un lector: %. Para cambiar de celular, quítalo primero en la caja: Menú, Lector de Yape. Si solo quieres ver la caja aquí, elige "No, solo quiero ver la caja".', actual;
  end if;
  llave := encode(extensions.gen_random_bytes(32), 'hex');
  insert into lectores (negocio_id, llave_hash, modelo)
    values (neg, extensions.digest(llave, 'sha256'), m) returning id into nuevo;
  insert into eventos (negocio_id, tipo, desde, hasta, detalle)
    values (neg, 'lector_nuevo', now(), now(), m);
  return jsonb_build_object('id', nuevo, 'llave', llave);
end $$;

create unique index lectores_uno_por_negocio on public.lectores (negocio_id);
drop index if exists public.lectores_negocio;
