-- 010 · Seguridad del registro (revisión de seguridad del 15/12/2026)
-- 1) Crear una cuenta exige SIEMPRE un código de invitación válido. Antes, un signUp sin código
--    (atacando directo la API) creaba un usuario vacío. Excepción: cuentas creadas a mano por SQL
--    con raw_app_meta_data->>'creado_a_mano' = 'true' (el usuario no puede poner ese dato: lo fija el servidor).
-- 2) Las funciones internas dejan de poder llamarse desde la API pública:
--    nuevo_negocio (disparador) y rls_auto_enable (disparador de eventos) para nadie;
--    mi_negocio solo para usuarios con sesión (la usan las políticas RLS).
-- Riesgo: el botón "Add user" del panel de Supabase ya no crea cuentas sin código (se crean por la caja o por SQL).

create or replace function public.nuevo_negocio()
returns trigger language plpgsql security definer set search_path = public
as $$
declare
  cod text := upper(trim(new.raw_user_meta_data->>'codigo'));
  nom text := trim(new.raw_user_meta_data->>'negocio');
begin
  if cod is null or cod = '' then
    if coalesce(new.raw_app_meta_data->>'creado_a_mano','') = 'true' then
      return new;
    end if;
    raise exception 'Se necesita un código de invitación';
  end if;
  update invitaciones set usado_por = new.id, usado_en = now()
    where codigo = cod and usado_por is null;
  if not found then
    raise exception 'Código de invitación no válido';
  end if;
  insert into negocios (nombre, usuario_id)
    values (left(coalesce(nullif(nom,''), 'Mi negocio'), 80), new.id);
  return new;
end
$$;

revoke execute on function public.nuevo_negocio() from public, anon, authenticated;
revoke execute on function public.rls_auto_enable() from public, anon, authenticated;
revoke execute on function public.mi_negocio() from public, anon;
grant execute on function public.mi_negocio() to authenticated;
