-- 014 · El mismo celular recupera su lugar de lector (16/12/2026)
-- Bug del primer piloto: al cerrar sesión, la app borra su llave; al volver a ingresar en el MISMO
-- celular, la base veía "ya hay un lector" y no lo dejaba activarse. Desde la v10 la app manda un
-- identificador propio del celular (se crea al instalar y no se borra al cerrar sesión). Si coincide
-- con el del lector actual, se le da una llave nueva y la anterior deja de valer. Otro celular sigue
-- rechazado como antes. Riesgo: bajo; los lectores de la v9 no tienen identificador y siguen igual.

alter table public.lectores add column if not exists dispositivo_hash bytea;
-- La columna no se agrega a los permisos de lectura: las pantallas no la ven.

drop function if exists public.lector_registrar(text);

create function public.lector_registrar(modelo text default null, dispositivo text default null)
returns jsonb language plpgsql security definer set search_path = public as $$
declare
  neg uuid := public.mi_negocio();
  hace bigint;
  llave text;
  nuevo uuid;
  act record;
  m text := left(coalesce(nullif(trim(modelo), ''), 'Celular Android'), 60);
  d bytea := case when length(coalesce(dispositivo, '')) between 16 and 100
                  then extensions.digest(dispositivo, 'sha256') end;
begin
  if neg is null then raise exception 'Esta cuenta no tiene negocio'; end if;
  select max((x->>'timestamp')::bigint) into hace
    from jsonb_array_elements(coalesce(auth.jwt()->'amr', '[]'::jsonb)) x
    where x->>'method' = 'password';
  if hace is null or hace < extract(epoch from now())::bigint - 600 then
    raise exception 'Vuelve a ingresar con la contraseña para activar el lector';
  end if;
  perform pg_advisory_xact_lock(hashtext(neg::text));
  llave := encode(extensions.gen_random_bytes(32), 'hex');
  select l.id, coalesce(l.modelo, 'otro celular') modelo, l.dispositivo_hash into act
    from lectores l where l.negocio_id = neg limit 1;
  if act.id is not null then
    if d is not null and act.dispositivo_hash = d then
      update lectores set llave_hash = extensions.digest(llave, 'sha256'), modelo = m, visto_en = now()
        where id = act.id;
      return jsonb_build_object('id', act.id, 'llave', llave);
    end if;
    raise exception 'Esta cuenta ya tiene un lector: %. Para cambiar de celular, quítalo primero en la caja: Menú, Lector de Yape. Si solo quieres ver la caja aquí, elige "No, solo quiero ver la caja".', act.modelo;
  end if;
  insert into lectores (negocio_id, llave_hash, modelo, dispositivo_hash)
    values (neg, extensions.digest(llave, 'sha256'), m, d) returning id into nuevo;
  insert into eventos (negocio_id, tipo, desde, hasta, detalle)
    values (neg, 'lector_nuevo', now(), now(), m);
  return jsonb_build_object('id', nuevo, 'llave', llave);
end $$;

revoke execute on function public.lector_registrar(text, text) from public, anon;
grant execute on function public.lector_registrar(text, text) to authenticated;
