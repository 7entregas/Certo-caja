-- 003 · Evento "pantalla", salidas del turno, configuración y señal de vida (aplicado el 08/12/2026)

-- Tipo de evento "pantalla" (caída de la pantalla de caja)
alter table public.eventos drop constraint eventos_tipo_check;
alter table public.eventos add constraint eventos_tipo_check
  check (tipo in ('lector','retraso','pantalla'));

-- Salidas de dinero del turno: [{motivo, monto, origen: 'efectivo'|'yape', hora}]
alter table public.turnos add column salidas jsonb not null default '[]';

-- configurado: ya pasó por "Configura tu caja". modo_hoy + modo_hoy_fecha: cambio solo por ese día.
alter table public.negocios add column configurado boolean not null default false;
alter table public.negocios add column modo_hoy text check (modo_hoy in ('dia','turnos'));
alter table public.negocios add column modo_hoy_fecha date;

grant update (configurado, modo_hoy, modo_hoy_fecha) on public.negocios to authenticated;

-- Señal de vida de Certo Lector (la hora la pone el servidor)
alter table public.negocios add column lector_visto timestamptz;

create function public.latido_lector()
returns void language sql security definer set search_path = public
as $$ update negocios set lector_visto = now() where usuario_id = auth.uid() $$;

grant execute on function public.latido_lector() to authenticated;
