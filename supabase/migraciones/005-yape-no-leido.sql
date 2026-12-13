-- 005 · Evento "no_leido": aviso de Yape que el lector no pudo leer (aplicado el 13/12/2026)
-- El lector lo registra con el texto del aviso; la caja lo muestra en "Revisa estos eventos"
-- y soporte lo ve en Supabase. Riesgo: ninguno para lo existente (solo agrega un tipo y una columna).

alter table public.eventos drop constraint eventos_tipo_check;
alter table public.eventos add constraint eventos_tipo_check
  check (tipo in ('lector','retraso','pantalla','no_leido'));

-- Texto del aviso que no se pudo leer (máx. 500 caracteres)
alter table public.eventos add column detalle text
  check (detalle is null or char_length(detalle) <= 500);
