-- 007 · Registro TEMPORAL de señales del lector (medición nocturna 12-13/12/2026)
-- Anota cada señal de vida (negocios.lector_visto) para ver huecos durante la noche.
-- Si el registro falla, la señal sigue igual (el error se ignora).
-- Se borra al terminar la medición: ver bloque "Para quitarlo" al final.

create table if not exists public.latidos_log (
  id bigint generated always as identity primary key,
  negocio_id uuid not null,
  visto timestamptz not null
);
alter table public.latidos_log enable row level security;
-- sin políticas: nadie la lee ni escribe desde la app; solo el administrador

create or replace function public.anotar_latido()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  begin
    insert into public.latidos_log(negocio_id, visto) values (new.id, new.lector_visto);
  exception when others then null;
  end;
  return new;
end $$;
revoke all on function public.anotar_latido() from public, anon, authenticated;

drop trigger if exists anotar_latido on public.negocios;
create trigger anotar_latido
  after update of lector_visto on public.negocios
  for each row when (new.lector_visto is distinct from old.lector_visto)
  execute function public.anotar_latido();

-- Para quitarlo:
-- drop trigger if exists anotar_latido on public.negocios;
-- drop function if exists public.anotar_latido();
-- drop table if exists public.latidos_log;
