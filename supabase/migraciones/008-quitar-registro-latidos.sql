-- 008 · Quita el registro temporal de la migración 007 (medición nocturna terminada el 13/12/2026)
drop trigger if exists anotar_latido on public.negocios;
drop function if exists public.anotar_latido();
drop table if exists public.latidos_log;
