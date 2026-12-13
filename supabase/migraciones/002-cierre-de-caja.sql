-- 002 · Ajustes del negocio, turnos, cierres y eventos (aplicado el 08/12/2026)

create function public.mi_negocio()
returns uuid language sql stable security definer set search_path = public
as $$ select id from negocios where usuario_id = auth.uid() $$;

alter table public.negocios add column tema text not null default 'azul';
alter table public.negocios add column modo_cierre text not null default 'dia'
  check (modo_cierre in ('dia','turnos'));
alter table public.negocios add column cajeros text[] not null default '{}';

grant update (tema, modo_cierre, cajeros) on public.negocios to authenticated;

create policy "cambiar mi negocio" on public.negocios
  for update to authenticated
  using (id = mi_negocio()) with check (id = mi_negocio());

alter table public.pagos add column turno_id uuid;
alter table public.pagos add column manual boolean not null default false;
alter table public.pagos add column revisado boolean not null default false;
alter table public.pagos add column revisado_por text;

grant update (revisado, revisado_por) on public.pagos to authenticated;

create policy "revisar mis pagos" on public.pagos
  for update to authenticated
  using (negocio_id = mi_negocio()) with check (negocio_id = mi_negocio());

create table public.turnos (
  id uuid primary key default gen_random_uuid(),
  negocio_id uuid not null references public.negocios(id) on delete cascade,
  cajero text not null,
  caja_inicial numeric(10,2) not null default 0,
  abierto_en timestamptz not null default now(),
  cerrado_en timestamptz,
  auto boolean not null default false
);

create table public.cierres (
  id uuid primary key default gen_random_uuid(),
  negocio_id uuid not null references public.negocios(id) on delete cascade,
  turno_id uuid references public.turnos(id) on delete set null,
  cajero text,
  desde timestamptz not null,
  hasta timestamptz not null,
  digital numeric(10,2) not null default 0,
  pagos int not null default 0,
  caja_inicial numeric(10,2),
  efectivo_contado numeric(10,2),
  salidas jsonb not null default '[]',
  efectivo_vendido numeric(10,2),
  total numeric(10,2) not null default 0,
  notas jsonb not null default '{}',
  deshecho boolean not null default false,
  creado_en timestamptz not null default now()
);

create table public.eventos (
  id uuid primary key default gen_random_uuid(),
  negocio_id uuid not null references public.negocios(id) on delete cascade,
  tipo text not null check (tipo in ('lector','retraso')),
  desde timestamptz not null,
  hasta timestamptz,
  pago_id uuid references public.pagos(id) on delete cascade,
  revisado boolean not null default false,
  revisado_por text,
  creado_en timestamptz not null default now()
);

alter table public.pagos add foreign key (turno_id) references public.turnos(id) on delete set null;

alter table public.turnos enable row level security;
alter table public.cierres enable row level security;
alter table public.eventos enable row level security;

grant select, insert, update on public.turnos, public.cierres, public.eventos to authenticated;

create policy "mis turnos" on public.turnos for all to authenticated
  using (negocio_id = mi_negocio()) with check (negocio_id = mi_negocio());
create policy "mis cierres" on public.cierres for all to authenticated
  using (negocio_id = mi_negocio()) with check (negocio_id = mi_negocio());
create policy "mis eventos" on public.eventos for all to authenticated
  using (negocio_id = mi_negocio()) with check (negocio_id = mi_negocio());

alter publication supabase_realtime add table public.turnos, public.cierres, public.eventos, public.negocios;
