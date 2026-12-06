-- Datos de prueba locales. NO ejecutar en producción.
-- Identificación: DNI 90000001–90000040 y periodos con observaciones SEED-DEMO.

BEGIN;

INSERT INTO persona (
    apellidos, nombres, tipo_documento, numero_documento, fecha_nacimiento,
    fecha_emision_dni, fecha_caducidad_dni, correo, grado_instruccion,
    direccion, departamento, provincia, distrito, genero, tipo_comision_afp,
    activo, fecha_vigencia_emo, aptitud_medica, contacto_emergencia_nombre,
    contacto_emergencia_telefono, contacto_emergencia_parentesco
)
SELECT
    'DEMO APELLIDO ' || lpad(g::text, 2, '0'),
    'NOMBRE ' || lpad(g::text, 2, '0'),
    'DNI',
    (90000000 + g)::text,
    DATE '1990-01-01' + (g || ' months')::interval,
    DATE '2018-01-15',
    DATE '2030-01-15',
    'demo' || lpad(g::text, 2, '0') || '@convecsa.pe',
    'SECUNDARIA',
    'Calle Demo ' || g || ', San Borja',
    'Lima',
    'Lima',
    'San Borja',
    CASE WHEN g % 2 = 0 THEN 'FEMENINO' ELSE 'MASCULINO' END,
    'FLUJO',
    TRUE,
    DATE '2027-06-30',
    'APTO',
    'Contacto Demo ' || g,
    '999000' || lpad(g::text, 3, '0'),
    'PADRE'
FROM generate_series(1, 40) AS g
ON CONFLICT (tipo_documento, numero_documento) DO NOTHING;

INSERT INTO persona_celular (persona_id, numero)
SELECT p.id, '999111' || right(p.numero_documento, 3)
FROM persona p
WHERE p.tipo_documento = 'DNI'
  AND p.numero_documento BETWEEN '90000001' AND '90000040'
  AND NOT EXISTS (
      SELECT 1 FROM persona_celular pc WHERE pc.persona_id = p.id
  );

INSERT INTO contrato (
    titulo, categoria_contrato_id, persona_id, fecha_inicio, fecha_fin,
    sueldo, activo, tipo_plantilla_id, metadata
)
SELECT
    CASE WHEN g <= 30 THEN 'Analista demo ' ELSE 'Operario demo ' END || lpad(g::text, 2, '0'),
    CASE WHEN g <= 30
        THEN (SELECT id FROM categoria_contrato WHERE codigo = 'RG_PLAZO_FIJO_OBRA' LIMIT 1)
        ELSE (SELECT id FROM categoria_contrato WHERE codigo = 'CONSTRUCCION_CIVIL' LIMIT 1)
    END,
    p.id,
    DATE '2025-01-01',
    DATE '2026-12-31',
    CASE WHEN g <= 30 THEN 2500 + (g * 50) ELSE 0 END,
    TRUE,
    (SELECT id FROM plantillas_contrato WHERE codigo = 'CSE' LIMIT 1),
    jsonb_build_object(
        'cargo', CASE WHEN g <= 30 THEN 'Analista' ELSE 'Operario' END,
        'proyecto', CASE WHEN g <= 30 THEN 'Administración' ELSE 'OBRA DEMO' END
    )
FROM generate_series(1, 40) AS g
JOIN persona p ON p.tipo_documento = 'DNI' AND p.numero_documento = (90000000 + g)::text
WHERE NOT EXISTS (
    SELECT 1 FROM contrato c WHERE c.persona_id = p.id AND c.titulo LIKE '%demo%'
);

INSERT INTO contrato (
    titulo, categoria_contrato_id, persona_id, fecha_inicio, fecha_fin,
    sueldo, activo, tipo_plantilla_id, metadata
)
SELECT
    'Segundo contrato demo ' || lpad(g::text, 2, '0'),
    (SELECT id FROM categoria_contrato WHERE codigo = 'RG_PLAZO_INDETERMINADO' LIMIT 1),
    p.id,
    DATE '2024-03-01',
    DATE '2024-12-31',
    2200,
    FALSE,
    (SELECT id FROM plantillas_contrato WHERE codigo = 'CSE' LIMIT 1),
    jsonb_build_object('cargo', 'Asistente', 'proyecto', 'Administración')
FROM generate_series(1, 5) AS g
JOIN persona p ON p.tipo_documento = 'DNI' AND p.numero_documento = (90000000 + g)::text
WHERE NOT EXISTS (
    SELECT 1 FROM contrato c WHERE c.persona_id = p.id AND c.titulo LIKE 'Segundo contrato demo%'
);

INSERT INTO contrato_cc (contrato_id, categoria, proyecto_id, afiliado_sindical, cuota_sindical, hijos_escolaridad)
SELECT c.id, 'OPERARIO', (SELECT id FROM proyecto WHERE codigo = '2003'), FALSE, 0, 0
FROM contrato c
JOIN persona p ON p.id = c.persona_id
WHERE p.numero_documento::int BETWEEN 90000031 AND 90000040
  AND c.activo
  AND NOT EXISTS (SELECT 1 FROM contrato_cc cc WHERE cc.contrato_id = c.id);

INSERT INTO periodo_nomina (anio, mes, estado, observaciones)
SELECT v.anio, v.mes, 'BORRADOR', 'SEED-DEMO'
FROM (VALUES (2026, 1), (2026, 2), (2026, 3)) AS v(anio, mes)
ON CONFLICT (anio, mes) DO NOTHING;

INSERT INTO asistencia_registro (
    persona_id, contrato_id, fecha, horas_esperadas, horas_trabajadas, estado, codigo
)
SELECT
    c.persona_id,
    c.id,
    d::date,
    CASE WHEN EXTRACT(ISODOW FROM d) BETWEEN 1 AND 5 THEN 8 ELSE 0 END,
    0,
    'PENDIENTE',
    'SM'
FROM contrato c
JOIN persona p ON p.id = c.persona_id
CROSS JOIN generate_series(DATE '2026-03-01', DATE '2026-03-31', INTERVAL '1 day') AS d
WHERE p.numero_documento::int BETWEEN 90000001 AND 90000030
  AND c.activo
ON CONFLICT (persona_id, fecha) DO NOTHING;

-- Usuarios de prueba para asignar como Personal Operativo en una obra.
-- Contraseña para todos: Convecsa2026!
INSERT INTO usuarios (username, correo, password_hash, rol, activo)
VALUES
    ('residente.demo', 'residente.demo@convecsa.pe',
     '$2b$10$Ummi/R/Giwc8a30El2jROerG8zn1qQQNEO3QHJ5VD2IZSXRkRGL5S', 'RESIDENTE', TRUE),
    ('supervisor.demo', 'supervisor.demo@convecsa.pe',
     '$2b$10$Ummi/R/Giwc8a30El2jROerG8zn1qQQNEO3QHJ5VD2IZSXRkRGL5S', 'SUPERVISOR', TRUE),
    ('almacen.demo', 'almacen.demo@convecsa.pe',
     '$2b$10$Ummi/R/Giwc8a30El2jROerG8zn1qQQNEO3QHJ5VD2IZSXRkRGL5S', 'ALMACEN', TRUE),
    ('soma.demo', 'soma.demo@convecsa.pe',
     '$2b$10$Ummi/R/Giwc8a30El2jROerG8zn1qQQNEO3QHJ5VD2IZSXRkRGL5S', 'INGENIERO_SOMA', TRUE)
ON CONFLICT (username) DO NOTHING;

COMMIT;
