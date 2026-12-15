-- 011 · Llave propia de cada lector (app v8), 15/12/2026
-- Objetivo: que solo un celular con Certo Lector registrado pueda guardar pagos reales.
-- Una pantalla con la sesión abierta ya no podrá (eso se activa en la 012, después de
-- instalar la v8 en los celulares de prueba; esta 011 no rompe nada de la v7).
--
-- Cómo funciona:
--  * Al entrar a Certo Lector con correo y contraseña, si el celular "recibe los Yapes",
--    la app llama a lector_registrar(): la base crea una llave secreta al azar, guarda solo
--    su huella (sha256) y se la devuelve una sola vez al celular.
--  * Solo funciona si la contraseña se escribió hace menos de 10 minutos (dato "amr" del
--    token). Una pantalla que lleva horas abierta no puede pedir una llave.
--  * Cada pago y cada señal de vida viajan con la llave (lector_pago, lector_senal).
--  * Varios lectores por negocio (máx. 5). El dueño los ve y los quita desde la caja.
--  * Cada lector nuevo deja un aviso por revisar en la caja (evento "lector_nuevo").
-- Riesgo: ninguno para la v7 (sigue usando latido_lector y el insert directo hasta la 012).

create table public.lectores (
  id uuid primary key default gen_random_uuid(),
  negocio_id uuid not null references public.negocios(id) on delete cascade,
  llave_hash bytea not null unique,
  modelo text,
  creado_en timestamptz not null default now(),
  visto_en timestamptz
);
create index lectores_negocio on public.lectores (negocio_id);
alter table public.lectores enable row level security;
create policy "ver mis lectores" on public.lectores for select to authenticated
  using (negocio_id = public.mi_negocio());
create policy "quitar mis lectores" on public.lectores for delete to authenticated
  using (negocio_id = public.mi_negocio());
revoke all on public.lectores from anon, authenticated;
grant select (id, negocio_id, modelo, creado_en, visto_en) on public.lectores to authenticated;
grant delete on public.lectores to authenticated;

alter table public.pagos add column lector_id uuid references public.lectores(id) on delete set null;

alter table public.eventos drop constraint eventos_tipo_check;
alter table public.eventos add constraint eventos_tipo_check
  check (tipo = any (array['lector','retraso','pantalla','no_leido','lector_nuevo']));

-- Registrar este celular como lector. Devuelve {"id":..., "llave":...} una sola vez.
create or replace function public.lector_registrar(modelo text default null)
returns jsonb language plpgsql security definer set search_path = public as $$
declare
  neg uuid := public.mi_negocio();
  hace bigint;
  llave text;
  nuevo uuid;
  m text := left(coalesce(nullif(trim(modelo), ''), 'Celular Android'), 60);
begin
  if neg is null then raise exception 'Esta cuenta no tiene negocio'; end if;
  select max((x->>'timestamp')::bigint) into hace
    from jsonb_array_elements(coalesce(auth.jwt()->'amr', '[]'::jsonb)) x
    where x->>'method' = 'password';
  if hace is null or hace < extract(epoch from now())::bigint - 600 then
    raise exception 'Vuelve a ingresar con la contraseña para activar el lector';
  end if;
  if (select count(*) from lectores where negocio_id = neg) >= 5 then
    raise exception 'Ya hay 5 lectores. Quita uno desde la caja: Menú, Lectores de Yape';
  end if;
  llave := encode(extensions.gen_random_bytes(32), 'hex');
  insert into lectores (negocio_id, llave_hash, modelo)
    values (neg, extensions.digest(llave, 'sha256'), m) returning id into nuevo;
  insert into eventos (negocio_id, tipo, desde, hasta, detalle)
    values (neg, 'lector_nuevo', now(), now(), m);
  return jsonb_build_object('id', nuevo, 'llave', llave);
end $$;

-- Id del lector dueño de la llave, dentro del negocio de la sesión; error si no vale.
create or replace function public.lector_de(llave text)
returns uuid language plpgsql stable security definer set search_path = public as $$
declare l uuid;
begin
  select id into l from lectores
    where negocio_id = public.mi_negocio()
      and llave_hash = extensions.digest(coalesce(llave, ''), 'sha256');
  if l is null then raise exception 'Lector no autorizado' using errcode = '28000'; end if;
  return l;
end $$;

-- Guardar un pago leído por el lector. Si ya existía (misma huella), no hace nada.
create or replace function public.lector_pago(llave text, pago jsonb)
returns void language plpgsql security definer set search_path = public as $$
declare l uuid := public.lector_de(llave); h text := pago->>'huella';
begin
  if h is null or not (h like 'yape-%' or h like 'prueba-%') then
    raise exception 'Huella no válida';
  end if;
  insert into pagos (negocio_id, monto, nombre, codigo, formato, recibido_en, huella, texto_original, lector_id)
  values (public.mi_negocio(), (pago->>'monto')::numeric, left(pago->>'nombre', 120),
          left(nullif(pago->>'codigo', ''), 10), pago->>'formato',
          (pago->>'recibido_en')::timestamptz, h, left(pago->>'texto_original', 500), l)
  on conflict (negocio_id, huella) do nothing;
  update lectores set visto_en = now() where id = l;
end $$;

-- Señal de vida del lector (reemplaza a latido_lector en la v8).
create or replace function public.lector_senal(llave text, info jsonb default null)
returns void language plpgsql security definer set search_path = public as $$
declare l uuid := public.lector_de(llave);
begin
  update lectores set visto_en = now() where id = l;
  update negocios set lector_visto = now(),
    lector_info = case when info is null or length(info::text) > 2000 then lector_info
                       else info || jsonb_build_object('recibido', now(), 'lector_id', l) end
  where id = public.mi_negocio();
end $$;

revoke execute on function public.lector_registrar(text), public.lector_de(text),
  public.lector_pago(text, jsonb), public.lector_senal(text, jsonb) from public, anon;
grant execute on function public.lector_registrar(text), public.lector_pago(text, jsonb),
  public.lector_senal(text, jsonb) to authenticated;
