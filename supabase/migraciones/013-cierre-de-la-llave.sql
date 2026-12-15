-- 013 · Cierre de la llave del lector (15/12/2026)
-- Desde aquí, los pagos reales (Yape) solo entran por lector_pago con la llave del lector.
-- Una pantalla con sesión abierta solo puede guardar pagos manuales (manual-…) o de prueba (prueba-…),
-- que la caja muestra marcados. Se borra latido_lector: la v7 deja de dar señal (señal para actualizar).

drop policy if exists "registrar mis pagos" on public.pagos;

create policy "registrar pagos manuales o de prueba" on public.pagos
  for insert to authenticated
  with check (
    negocio_id in (select id from public.negocios where usuario_id = (select auth.uid()))
    and lector_id is null
    and (
      (coalesce(manual, false) and huella like 'manual-%')
      or (not coalesce(manual, false) and huella like 'prueba-%')
    )
  );

drop function if exists public.latido_lector(jsonb);
