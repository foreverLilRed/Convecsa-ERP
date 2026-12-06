-- La entidad RentaQuintaConfiguracion declara `vigente_desde` (obligatoria) pero la
-- migración V30 creó la tabla sin esa columna. Al liquidar RCC la consulta fallaba con
-- "column rqc1_0.vigente_desde does not exist" y devolvía un 500.
--
-- Se agrega la columna con un valor por defecto razonable (1 de enero del año de la fila).

ALTER TABLE renta_quinta_configuracion
    ADD COLUMN IF NOT EXISTS vigente_desde DATE;

UPDATE renta_quinta_configuracion
SET vigente_desde = make_date(anio, 1, 1)
WHERE vigente_desde IS NULL;

ALTER TABLE renta_quinta_configuracion
    ALTER COLUMN vigente_desde SET NOT NULL;
