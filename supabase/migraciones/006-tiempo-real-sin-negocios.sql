-- 006 · Quitar "negocios" del tiempo real (aplicado el 13/12/2026)
-- Ninguna pantalla escucha cambios de negocios desde el 12/12 (la señal del lector va por consulta).
-- Antes, cada señal del lector (cada ~60 s) generaba un mensaje en vivo que nadie usaba.
-- Riesgo: bajo. Para deshacer: alter publication supabase_realtime add table public.negocios;

alter publication supabase_realtime drop table public.negocios;
