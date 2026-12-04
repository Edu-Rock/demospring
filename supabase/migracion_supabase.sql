-- =====================================================================
-- Migracion para Supabase (SQL Editor)  -  proyecto demospring
-- Ejecutar DESPUES de que Spring Boot haya creado las tablas
-- canchas, reservas y campeonatos (o creelas antes con el mismo esquema).
-- =====================================================================

-- 1) Llave foranea real: no se pueden registrar reservas de canchas
--    inexistentes ni borrar canchas que tengan reservas.
ALTER TABLE public.reservas
    DROP CONSTRAINT IF EXISTS fk_reservas_cancha;
ALTER TABLE public.reservas
    ADD CONSTRAINT fk_reservas_cancha
    FOREIGN KEY (id_cancha) REFERENCES public.canchas (id_cancha)
    ON DELETE RESTRICT;

-- 2) Indice para la consulta de cruce de horarios (cancha + fecha)
CREATE INDEX IF NOT EXISTS idx_reservas_cancha_fecha
    ON public.reservas (id_cancha, fecha_reserva);

-- 3) Restriccion de exclusion: PostgreSQL impide que dos reservas activas
--    de la misma cancha se solapen, incluso con peticiones simultaneas.
CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE public.reservas
    DROP CONSTRAINT IF EXISTS reservas_sin_cruce;
ALTER TABLE public.reservas
    ADD CONSTRAINT reservas_sin_cruce
    EXCLUDE USING gist (
        id_cancha WITH =,
        tsrange(fecha_reserva + hora_inicio, fecha_reserva + hora_fin) WITH &&
    )
    WHERE (estado_reserva IS DISTINCT FROM 'CANCELADA');

-- 4) Integridad de datos basica
ALTER TABLE public.reservas
    DROP CONSTRAINT IF EXISTS chk_reservas_horas;
ALTER TABLE public.reservas
    ADD CONSTRAINT chk_reservas_horas CHECK (hora_fin > hora_inicio);

-- 5) Row Level Security: bloquea el acceso desde la API publica de Supabase
--    (anon / authenticated). La conexion JDBC de Spring Boot usa el rol
--    postgres, que no se ve afectado. Sin politicas = acceso denegado.
ALTER TABLE public.canchas      ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.reservas     ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.campeonatos  ENABLE ROW LEVEL SECURITY;

-- 6) Tabla residual de las practicas iniciales (DESTRUCTIVO: revisa antes).
-- DROP TABLE IF EXISTS public."Contactos";

-- 7) Si antes se ejecuto el script de Gemini (supabase_mejoras.sql), existe una
--    segunda restriccion identica con otro nombre. Se elimina para no duplicar.
ALTER TABLE public.reservas
    DROP CONSTRAINT IF EXISTS excluir_cruce_reservas;

-- 8) Normaliza estados antiguos a MAYUSCULAS (el backend ahora valida los valores)
UPDATE public.canchas  SET estado = UPPER(TRIM(estado)) WHERE estado IS NOT NULL;
UPDATE public.reservas SET estado_reserva = UPPER(TRIM(estado_reserva)) WHERE estado_reserva IS NOT NULL;
UPDATE public.campeonatos SET estado = UPPER(TRIM(estado)) WHERE estado IS NOT NULL;

-- Verificacion: deberia listar solo reservas_sin_cruce, chk_reservas_horas y fk_reservas_cancha (+ la PK)
-- SELECT conname FROM pg_constraint WHERE conrelid = 'public.reservas'::regclass;

-- =====================================================================
-- 9) Campeonatos (semana 7): equipos, jugadores, partidos y goles.
--    Spring Boot crea estas tablas solo (ddl-auto=update). Despues de
--    arrancar el backend una vez con la nueva version, ejecutar:
-- =====================================================================
ALTER TABLE public.equipos    ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.jugadores  ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.partidos   ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.goles      ENABLE ROW LEVEL SECURITY;

-- Indices para las consultas del torneo
CREATE INDEX IF NOT EXISTS idx_equipos_campeonato  ON public.equipos (id_campeonato);
CREATE INDEX IF NOT EXISTS idx_partidos_campeonato ON public.partidos (id_campeonato, fase);
CREATE INDEX IF NOT EXISTS idx_goles_partido       ON public.goles (id_partido);

-- Un equipo no puede repetir nombre dentro del mismo campeonato
CREATE UNIQUE INDEX IF NOT EXISTS uq_equipos_campeonato_nombre
    ON public.equipos (id_campeonato, LOWER(nombre));

-- Campeonatos creados antes de esta version quedaron EN_CURSO sin equipos:
-- se reabren las inscripciones para poder inscribir equipos.
UPDATE public.campeonatos c SET estado = 'INSCRIPCIONES'
WHERE estado = 'EN_CURSO'
  AND NOT EXISTS (SELECT 1 FROM public.partidos p WHERE p.id_campeonato = c.id_campeonato);

-- =====================================================================
-- 10) Login con Google (fase 5): tabla usuarios y reservas en linea.
--     Spring Boot crea la tabla y la columna solo (ddl-auto=update).
--     Despues de arrancar el backend una vez con la nueva version, ejecutar:
-- =====================================================================
ALTER TABLE public.usuarios ENABLE ROW LEVEL SECURITY;

-- Busqueda rapida de "Mis reservas"
CREATE INDEX IF NOT EXISTS idx_reservas_usuario ON public.reservas (id_usuario);

-- Verificacion:
-- SELECT id_usuario, email, nombre, rol, ultimo_acceso FROM public.usuarios ORDER BY id_usuario;

-- =====================================================================
-- 11) Pagos con Yape (fase 6): tabla pagos y columna reservas.metodo_pago.
--     Spring Boot las crea solo (ddl-auto=update). Despues de arrancar
--     el backend una vez con la nueva version, ejecutar:
-- =====================================================================
ALTER TABLE public.pagos ENABLE ROW LEVEL SECURITY;

-- Solo valores conocidos en el metodo de pago
ALTER TABLE public.reservas DROP CONSTRAINT IF EXISTS chk_reservas_metodo_pago;
ALTER TABLE public.reservas
    ADD CONSTRAINT chk_reservas_metodo_pago CHECK (metodo_pago IS NULL OR metodo_pago IN ('YAPE', 'EFECTIVO'));

-- Verificacion:
-- SELECT p.id_pago, p.id_reserva, p.metodo, p.monto, p.estado, p.detalle, p.id_externo, p.fecha_pago
-- FROM public.pagos p ORDER BY p.id_pago DESC;

-- =====================================================================
-- 12) Comunicados (fase 7). Spring Boot crea la tabla sola (ddl-auto=update).
--     Despues de arrancar el backend una vez con la nueva version, ejecutar:
-- =====================================================================
ALTER TABLE public.comunicados ENABLE ROW LEVEL SECURITY;

-- Portada: vigentes ordenados por fijado y fecha
CREATE INDEX IF NOT EXISTS idx_comunicados_portada ON public.comunicados (fijado DESC, fecha_publicacion DESC);

-- Verificacion:
-- SELECT id_comunicado, tipo, fijado, automatico, titulo, vence_el, referencia FROM public.comunicados ORDER BY id_comunicado DESC;

-- =====================================================================
-- 13) Inscripcion en linea de equipos. Spring Boot crea las tablas
--     solicitudes_inscripcion y solicitud_jugadores y la columna
--     campeonatos.modo_inscripcion (ddl-auto=update). Despues ejecutar:
-- =====================================================================
ALTER TABLE public.solicitudes_inscripcion ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.solicitud_jugadores     ENABLE ROW LEVEL SECURITY;

-- Campeonatos anteriores: inscripcion en linea con aprobacion del administrador
UPDATE public.campeonatos SET modo_inscripcion = 'APROBACION' WHERE modo_inscripcion IS NULL;

-- Una cuenta solo puede tener una solicitud activa (pendiente o aprobada) por campeonato
CREATE UNIQUE INDEX IF NOT EXISTS uq_solicitud_activa_por_cuenta
    ON public.solicitudes_inscripcion (id_campeonato, id_usuario)
    WHERE estado IN ('PENDIENTE', 'APROBADA');

-- Verificacion:
-- SELECT id_solicitud, id_campeonato, nombre_equipo, estado, id_equipo FROM public.solicitudes_inscripcion ORDER BY 1 DESC;

-- =====================================================================
-- 14) Codigo de reserva y check-in (mejora 1). Spring Boot crea las
--     columnas reservas.codigo y reservas.fecha_asistencia (ddl-auto=update)
--     y, al arrancar, da codigo a las reservas de hoy en adelante.
--     Despues de arrancar el backend una vez con la nueva version, ejecutar:
-- =====================================================================
CREATE UNIQUE INDEX IF NOT EXISTS uq_reservas_codigo ON public.reservas (codigo);

-- Verificacion:
-- SELECT id_reserva, codigo, fecha_reserva, estado_reserva, fecha_asistencia FROM public.reservas ORDER BY id_reserva DESC;

-- =====================================================================
-- 15) Precio por franja horaria (mejora 2). Spring Boot crea la columna
--     canchas.precio_hora_punta (ddl-auto=update). null = la cancha cobra
--     siempre el precio normal. La hora punta se configura con
--     HORA_PUNTA_DESDE (18:00) y PUNTA_FINES_DE_SEMANA (true). Despues ejecutar:
-- =====================================================================
ALTER TABLE public.canchas DROP CONSTRAINT IF EXISTS chk_canchas_precio_punta;
ALTER TABLE public.canchas
    ADD CONSTRAINT chk_canchas_precio_punta CHECK (precio_hora_punta IS NULL OR precio_hora_punta > 0);

-- Ejemplo: hora punta a S/ 100 en la cancha 1
-- UPDATE public.canchas SET precio_hora_punta = 100 WHERE id_cancha = 1;

-- =====================================================================
-- 16) Servicios de la cancha (mejora 3). Spring Boot crea la columna
--     canchas.servicios (ddl-auto=update): texto separado por comas con
--     BANOS, VESTUARIOS, ESTACIONAMIENTO, ILUMINACION, QUIOSCO, TECHADA.
--     No hace falta ejecutar nada. Ejemplo para cargar datos:
-- =====================================================================
-- UPDATE public.canchas SET servicios = 'BANOS,VESTUARIOS,ILUMINACION' WHERE id_cancha = 1;
-- SELECT id_cancha, nombre, modalidad, tipo_grass, precio_hora, precio_hora_punta, servicios FROM public.canchas;

-- =====================================================================
-- 17) Cancha ocupada durante el torneo (mejora 4). Spring Boot crea las
--     columnas reservas.origen y partidos.id_reserva (ddl-auto=update).
--     Cada partido programado es una reserva con origen = 'TORNEO' y total 0:
--     la restriccion EXCLUDE de la seccion 3 tambien protege esos horarios.
--     Despues de arrancar el backend una vez con la nueva version, ejecutar:
-- =====================================================================
ALTER TABLE public.reservas DROP CONSTRAINT IF EXISTS chk_reservas_origen;
ALTER TABLE public.reservas
    ADD CONSTRAINT chk_reservas_origen CHECK (origen IS NULL OR origen IN ('TORNEO'));

CREATE UNIQUE INDEX IF NOT EXISTS uq_partidos_reserva ON public.partidos (id_reserva) WHERE id_reserva IS NOT NULL;

-- Verificacion:
-- SELECT p.id_partido, r.id_reserva, r.id_cancha, r.fecha_reserva, r.hora_inicio, r.hora_fin, r.cliente_nombre
-- FROM public.partidos p JOIN public.reservas r ON r.id_reserva = p.id_reserva ORDER BY r.fecha_reserva, r.hora_inicio;
