-- 017 · Cierra dos huecos de seguridad (revisión del 18/12/2026, antes del lanzamiento del 06/01/2027). Aplicado el 18/12/2026.
-- Probado antes en la base real (todo deshecho): monto 999 999 y monto ilegible no se guardan, S/ 20.50 sí;
-- pago manual de S/ 0.05 rechazado; quedan 0 permisos sobrantes.
--
-- 1) Permisos que sobran: las cuentas (anon = sin sesión, authenticated = con sesión)
--    tenían TRUNCATE (vaciar una tabla entera), TRIGGER y REFERENCES en todas las tablas.
--    Certo nunca los usa. Se quitan, también para tablas futuras.
--
-- 2) Montos imposibles: alguien que imite a Certo Lector podía guardar un "Yape" de cualquier monto.
--    Ahora la base solo guarda pagos entre S/ 0.10 y S/ 50 000.
--    · lector_pago descarta en silencio un pago fuera de rango (o con monto/formato ilegible):
--      si diera error, la app se quedaría trabada en ese pago y no subiría los siguientes.
--    · Regla en la tabla pagos para todo lo demás (pago manual desde la caja).
--
-- Riesgo: bajo. Los 21 pagos guardados al 18/12 van de S/ 0.30 a S/ 106.

revoke truncate, trigger, references on all tables in schema public from anon, authenticated;
alter default privileges in schema public revoke truncate, trigger, references on tables from anon, authenticated;

alter table public.pagos add constraint pagos_monto_rango check (monto between 0.10 and 50000);

create or replace function public.lector_pago(llave text, pago jsonb)
 returns void
 language plpgsql
 security definer
 set search_path to 'public'
as $function$
declare l uuid := public.lector_de(llave); h text := pago->>'huella'; m numeric;
begin
  if h is null or not (h like 'yape-%' or h like 'prueba-%') then
    raise exception 'Huella no válida';
  end if;
  update lectores set visto_en = now() where id = l;
  begin m := (pago->>'monto')::numeric; exception when others then m := null; end;
  -- Monto imposible o formato desconocido: no se guarda, y la app lo da por subido (no se traba la cola).
  if m is null or m < 0.10 or m > 50000 or coalesce(pago->>'formato', '') not in ('A', 'B') then
    return;
  end if;
  insert into pagos (negocio_id, monto, nombre, codigo, formato, recibido_en, huella, texto_original, lector_id)
  values (public.mi_negocio(), m, left(pago->>'nombre', 120),
          left(nullif(pago->>'codigo', ''), 10), pago->>'formato',
          (pago->>'recibido_en')::timestamptz, h, left(pago->>'texto_original', 500), l)
  on conflict (negocio_id, huella) do nothing;
end $function$;
