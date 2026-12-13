-- 001 · Tablas base (aplicado el 07/12/2026)
-- Un negocio = un usuario de Supabase Auth. El lector y la caja inician sesión con ese usuario.

create table public.negocios (
  id uuid primary key default gen_random_uuid(),
  nombre text not null,
  usuario_id uuid not null unique references auth.users(id) on delete cascade,
  creado_en timestamptz not null default now()
);

create table public.pagos (
  id uuid primary key default gen_random_uuid(),
  negocio_id uuid not null references public.negocios(id) on delete cascade,
  monto numeric(10,2) not null check (monto > 0),
  nombre text not null,
  codigo text,
  formato text not null check (formato in ('A','B')),
  recibido_en timestamptz not null,
  creado_en timestamptz not null default now(),
  huella text not null,
  texto_original text,
  unique (negocio_id, huella)
);

create index pagos_negocio_fecha on public.pagos (negocio_id, recibido_en desc);

alter table public.negocios enable row level security;
alter table public.pagos enable row level security;

grant select on public.negocios to authenticated;
grant select, insert on public.pagos to authenticated;

create policy "ver mi negocio" on public.negocios
  for select to authenticated
  using (usuario_id = (select auth.uid()));

create policy "ver mis pagos" on public.pagos
  for select to authenticated
  using (negocio_id in (select id from public.negocios where usuario_id = (select auth.uid())));

create policy "registrar mis pagos" on public.pagos
  for insert to authenticated
  with check (negocio_id in (select id from public.negocios where usuario_id = (select auth.uid())));

alter publication supabase_realtime add table public.pagos;
