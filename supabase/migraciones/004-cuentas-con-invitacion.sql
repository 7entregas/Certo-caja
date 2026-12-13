-- 004 · Cuentas nuevas con código de invitación (aplicado el 08/12/2026)
-- Al crear cuenta desde la caja (signUp con 'codigo' y 'negocio' en los metadatos), el disparador
-- valida el código, lo marca usado y crea el negocio. Si el código no existe o ya se usó, la cuenta no se crea.
-- Cuentas creadas a mano en el panel (sin código) no pasan por la validación.
-- La tabla invitaciones no tiene políticas: solo se lee desde el SQL Editor.
-- NOTA: los códigos reales NO van en este repositorio público (están en la base y en el doc privado del autor).

create table public.invitaciones (
  codigo text primary key,
  nota text,
  usado_por uuid references auth.users(id) on delete set null,
  usado_en timestamptz,
  creado_en timestamptz not null default now()
);

alter table public.invitaciones enable row level security;

create function public.nuevo_negocio()
returns trigger language plpgsql security definer set search_path = public
as $$
declare
  cod text := upper(trim(new.raw_user_meta_data->>'codigo'));
  nom text := trim(new.raw_user_meta_data->>'negocio');
begin
  if cod is null or cod = '' then
    return new;
  end if;
  update invitaciones set usado_por = new.id, usado_en = now()
    where codigo = cod and usado_por is null;
  if not found then
    raise exception 'Código de invitación no válido';
  end if;
  insert into negocios (nombre, usuario_id)
    values (coalesce(nullif(nom,''), 'Mi negocio'), new.id);
  return new;
end
$$;

create trigger al_crear_usuario
  after insert on auth.users
  for each row execute function public.nuevo_negocio();

-- Códigos: se crean así (valor real fuera del repo)
-- insert into public.invitaciones (codigo, nota) values ('CERTO-XXXX', 'nombre del negocio');
