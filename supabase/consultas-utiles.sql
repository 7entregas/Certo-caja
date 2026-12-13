-- Consultas de soporte y diagnóstico (solo lectura salvo que se indique)

-- Última señal de cada lector y hace cuántos segundos
select nombre, lector_visto,
  extract(epoch from now() - lector_visto)::int as segundos
from negocios order by lector_visto desc nulls last;

-- Pagos de hoy de un negocio (hora Lima), con retraso en segundos
select recibido_en at time zone 'America/Lima' as hora, monto, nombre, codigo,
  extract(epoch from creado_en - recibido_en)::numeric(8,1) as retraso_s, huella
from pagos
where negocio_id = (select id from negocios where nombre = 'Bodega de prueba')
  and recibido_en >= date_trunc('day', now() at time zone 'America/Lima') at time zone 'America/Lima'
order by recibido_en desc;

-- Tiempo promedio celular -> Supabase (sin pruebas ni manuales)
select count(*), avg(extract(epoch from creado_en - recibido_en))::numeric(6,2) as prom_s,
  max(extract(epoch from creado_en - recibido_en))::numeric(6,2) as max_s
from pagos where huella not like 'prueba-%' and huella not like 'manual-%';

-- Huecos del lector registrados (eventos 'lector')
select n.nombre, e.desde, e.hasta, extract(epoch from e.hasta - e.desde)::int as segundos
from eventos e join negocios n on n.id = e.negocio_id
where e.tipo = 'lector' order by e.desde desc limit 20;

-- Códigos de invitación y su uso
select codigo, nota, usado_en from invitaciones order by creado_en;

-- Cantidades por tabla
select (select count(*) from negocios) negocios, (select count(*) from pagos) pagos,
  (select count(*) from turnos) turnos, (select count(*) from cierres) cierres,
  (select count(*) from eventos) eventos;
