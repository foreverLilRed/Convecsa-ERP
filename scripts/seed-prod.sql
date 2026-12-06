-- Seeder de datos realistas para PRODUCCION.
--
-- Genera 60 personas: 20 administrativas (régimen general) y 40 obreros de
-- construcción civil, con contratos, asistencia, tareo y periodos.
--
-- Identificación de los datos generados: DNI 70000001..70000060 y correos @convecsa.pe.
-- Para borrar solo lo generado:
--   DELETE FROM persona WHERE numero_documento BETWEEN '70000001' AND '70000060';
--
-- Ejecutar SIEMPRE después de seed-prod-limpiar.sql:
--   docker exec -i convecsa-erp-postgres-1 psql -U convecsa -d convecsa -v ON_ERROR_STOP=1 < scripts/seed-prod.sql

BEGIN;

-- ---------------------------------------------------------------------------
-- 0. Listas de nombres peruanos
-- ---------------------------------------------------------------------------
CREATE TEMP TABLE tmp_nombres ON COMMIT DROP AS
SELECT 1 AS id,
    ARRAY[
        'MARÍA ELENA','JOSÉ ANTONIO','LUZ MARINA','CARLOS ALBERTO','ANA CECILIA',
        'LUIS MIGUEL','ROSA MERCEDES','JORGE LUIS','CARMEN ROSA','PEDRO PABLO',
        'SILVIA PATRICIA','RAÚL ANDRÉS','GLORIA ISABEL','MIGUEL ÁNGEL','VERÓNICA ELENA',
        'FERNANDO JAVIER','SANDRA LUCÍA','RICARDO MANUEL','MÓNICA DEL PILAR','EDUARDO ALONSO',
        'JUAN CARLOS','MARTHA','WILMER','ELVIS','WALTER','NÉSTOR','FREDY','JULIO CÉSAR',
        'MARIO','EFRAÍN','ALEXANDER','SEGUNDO','SANTOS','WILSON','ELMER','HIPÓLITO',
        'YONY','JAVIER','CIRILO','ANTONIO','PABLO','ISIDRO','MÁXIMO','TEODORO',
        'GREGORIO','EUSEBIO','ROBERTO','LUCIANO','MELQUIADES','BENJAMÍN','ELEUTERIO',
        'EMILIO','FORTUNATO','ADOLFO','ROMÁN','SIXTO','AMADEO','DIONICIO','SANTIAGO','TORIBIO'
    ] AS nombres,
    ARRAY[
        'QUISPE','MAMANI','HUAMÁN','CONDORI','FLORES','ROJAS','SÁNCHEZ','GARCÍA',
        'RODRÍGUEZ','FERNÁNDEZ','TORRES','VÁSQUEZ','RAMOS','CASTILLO','CHÁVEZ',
        'VARGAS','GUTIÉRREZ','ESPINOZA','MENDOZA','PALOMINO','CÁCERES','SALAZAR',
        'VEGA','RIVERA','CORDERO','AGUILAR','PAREDES','BENITES','LEÓN','CAMPOS'
    ] AS apellidos,
    ARRAY[
        'SAN JUAN DE LURIGANCHO','SAN MARTÍN DE PORRES','COMAS','VILLA EL SALVADOR',
        'ATE','SANTA ANITA','LOS OLIVOS','INDEPENDENCIA','EL AGUSTINO','PUENTE PIEDRA',
        'SURQUILLO','MIRAFLORES','SAN BORJA','LA MOLINA','SANTIAGO DE SURCO'
    ] AS distritos;

-- ---------------------------------------------------------------------------
-- 1. Personas
-- ---------------------------------------------------------------------------
CREATE TEMP TABLE tmp_persona ON COMMIT DROP AS
SELECT
    g AS n,
    (SELECT nombres FROM tmp_nombres)[g] AS nombres,
    -- Apellido paterno y materno con índices distintos para no repetir
    (SELECT apellidos FROM tmp_nombres)[1 + ((g * 7) % 30)] || ' ' ||
        (SELECT apellidos FROM tmp_nombres)[1 + ((((g * 7) % 30) + 1 + (g % 5)) % 30)] AS apellidos,
    (SELECT distritos FROM tmp_nombres)[1 + ((g * 7) % 15)] AS distrito
FROM generate_series(1, 60) AS g;

INSERT INTO persona (
    apellidos, nombres, tipo_documento, numero_documento, fecha_nacimiento,
    fecha_emision_dni, fecha_caducidad_dni, correo, grado_instruccion,
    direccion, departamento, provincia, distrito, genero, tipo_comision_afp,
    activo, fecha_vigencia_emo, aptitud_medica, contacto_emergencia_nombre,
    contacto_emergencia_telefono, contacto_emergencia_parentesco, pension, cuspp
)
SELECT
    t.apellidos,
    t.nombres,
    'DNI',
    lpad((70000000 + t.n)::text, 8, '0'),
    DATE '1980-01-15' + ((t.n * 137) % 8000) * INTERVAL '1 day',
    DATE '2020-03-10' + ((t.n * 11) % 900) * INTERVAL '1 day',
    DATE '2031-03-10' + ((t.n * 11) % 900) * INTERVAL '1 day',
    -- Correo institucional único: nombre.apellido, con el índice solo si hace falta
    lower(translate(
        split_part(t.nombres, ' ', 1) || '.' || split_part(t.apellidos, ' ', 1),
        'áéíóúÁÉÍÓÚñÑüÜ', 'aeiouAEIOUnNuU'
    )) || '@convecsa.pe',
    CASE WHEN t.n % 3 = 0 THEN 'UNIVERSITARIO'
         WHEN t.n % 3 = 1 THEN 'TECNICO'
         ELSE 'SECUNDARIA' END,
    'Jr. ' || split_part(t.apellidos, ' ', 1) || ' ' || (100 + ((t.n * 37) % 900)),
    CASE WHEN t.n % 4 = 0 THEN 'CAJAMARCA' ELSE 'LIMA' END,
    CASE WHEN t.n % 4 = 0 THEN 'CAJAMARCA' ELSE 'LIMA' END,
    t.distrito,
    CASE WHEN t.n % 2 = 0 THEN 'FEMENINO' ELSE 'MASCULINO' END,
    CASE WHEN t.n % 5 = 0 THEN 'MIXTA' ELSE 'FLUJO' END,
    TRUE,
    DATE '2026-01-01' + ((t.n * 29) % 400) * INTERVAL '1 day',
    'APTO',
    'FAMILIAR DE ' || split_part(t.apellidos, ' ', 1),
    '9' || lpad((((t.n * 9876543) % 100000000))::text, 8, '0'),
    CASE WHEN t.n % 3 = 0 THEN 'MADRE' WHEN t.n % 3 = 1 THEN 'PADRE' ELSE 'CÓNYUGE' END,
    CASE WHEN t.n % 4 = 0 THEN 'ONP'
         ELSE (ARRAY['INTEGRA','PRIMA','HABITAT','PROFUTURO'])[1 + (t.n % 4)] END,
    CASE WHEN t.n % 4 = 0 THEN NULL
         ELSE lpad((((t.n * 31415926) % 100000000000))::text, 12, '0') END
FROM tmp_persona t;

-- Celulares
INSERT INTO persona_celular (persona_id, numero)
SELECT p.id, '9' || lpad((((row_number() OVER (ORDER BY p.id) * 7654321) % 100000000))::text, 8, '0')
FROM persona p
WHERE p.numero_documento::int BETWEEN 70000001 AND 70000060;

-- Cuenta bancaria principal, CCI de 20 dígitos
INSERT INTO persona_cuenta_bancaria (persona_id, banco, numero_cuenta, cci, principal)
SELECT
    p.id,
    (ARRAY['BCP','INTERBANK','BBVA','SCOTIABANK'])[1 + (row_number() OVER (ORDER BY p.id) % 4)],
    lpad((((row_number() OVER (ORDER BY p.id) * 4815162) % 100000000000))::text, 12, '0'),
    '002' || lpad((((row_number() OVER (ORDER BY p.id) * 2718281) % 1000000000))::text, 9, '0')
        || lpad((((row_number() OVER (ORDER BY p.id) * 1618033) % 100000000))::text, 8, '0'),
    TRUE
FROM persona p
WHERE p.numero_documento::int BETWEEN 70000001 AND 70000060;

-- ---------------------------------------------------------------------------
-- 2. Contratos
-- ---------------------------------------------------------------------------
-- Administrativos (1..20): régimen general
INSERT INTO contrato (
    titulo, categoria_contrato_id, persona_id, fecha_inicio, fecha_fin,
    sueldo, activo, tipo_plantilla_id, metadata
)
SELECT
    'Contrato administrativo - ' || p.apellidos || ', ' || p.nombres,
    (SELECT id FROM categoria_contrato
      WHERE codigo = CASE
          WHEN (p.numero_documento::int % 3) = 0 THEN 'RG_PLAZO_INDETERMINADO'
          ELSE 'RG_PLAZO_FIJO_OBRA'
      END
      LIMIT 1),
    p.id,
    DATE '2025-01-01' + ((p.numero_documento::int % 60) * 5) * INTERVAL '1 day',
    CASE WHEN p.numero_documento::int % 3 = 0 THEN NULL ELSE DATE '2026-12-31' END,
    2200 + ((p.numero_documento::int % 20) * 180),
    TRUE,
    1,
    jsonb_build_object(
        'cargo', (ARRAY[
            'Asistente Administrativo','Analista de Recursos Humanos','Contador',
            'Asistente Contable','Jefe de Almacén','Ingeniero de Seguridad',
            'Asistente de Gerencia','Analista de Costos','Supervisor Administrativo',
            'Coordinador de Logística'
        ])[1 + (p.numero_documento::int % 10)],
        'proyecto', 'Administración',
        'ciudad_firma', 'Lima'
    )
FROM persona p
WHERE p.numero_documento::int BETWEEN 70000001 AND 70000020;

-- Obreros (21..60): construcción civil
INSERT INTO contrato (
    titulo, categoria_contrato_id, persona_id, fecha_inicio, fecha_fin,
    sueldo, activo, tipo_plantilla_id, metadata
)
SELECT
    'Contrato de obra - ' || p.apellidos || ', ' || p.nombres,
    (SELECT id FROM categoria_contrato WHERE codigo = 'RCC_OBRA_PARTIDA' LIMIT 1),
    p.id,
    DATE '2025-06-01' + ((p.numero_documento::int % 40) * 4) * INTERVAL '1 day',
    DATE '2026-12-31',
    0,
    TRUE,
    1,
    jsonb_build_object(
        'cargo', (ARRAY['Operario','Oficial','Peón'])[1 + (p.numero_documento::int % 3)],
        'proyecto', 'Obra',
        'ciudad_firma', 'Lima'
    )
FROM persona p
WHERE p.numero_documento::int BETWEEN 70000021 AND 70000060;

-- Ficha de construcción civil: obra, categoría y beneficios
INSERT INTO contrato_cc (
    contrato_id, categoria, especialidad_bae, afiliado_sindical, cuota_sindical,
    hijos_escolaridad, proyecto_id, centro_costo
)
SELECT
    c.id,
    (ARRAY['OPERARIO','OFICIAL','PEON'])[1 + (p.numero_documento::int % 3)],
    CASE WHEN p.numero_documento::int % 3 = 0
        THEN (ARRAY['SOLDADOR_6G','ELECTROMECANICO','TOPOGRAFO','EQUIPO_PESADO','EQUIPO_MEDIANO'])[1 + (p.numero_documento::int % 5)]
        ELSE NULL END,
    (p.numero_documento::int % 4) = 0,
    CASE WHEN (p.numero_documento::int % 4) = 0 THEN 40 ELSE 0 END,
    p.numero_documento::int % 3,
    (SELECT id FROM proyecto WHERE codigo =
        (ARRAY['0000','2001','2002','2003'])[1 + (p.numero_documento::int % 4)] LIMIT 1),
    'MANO DE OBRA'
FROM contrato c
JOIN persona p ON p.id = c.persona_id
WHERE p.numero_documento::int BETWEEN 70000021 AND 70000060;

-- ---------------------------------------------------------------------------
-- 3. Nómina administrativa: periodos y asistencia
-- ---------------------------------------------------------------------------
INSERT INTO periodo_nomina (anio, mes, estado, observaciones)
SELECT v.anio, v.mes, CASE WHEN v.mes = 10 THEN 'CERRADO' ELSE 'BORRADOR' END, NULL
FROM (VALUES (2026, 10), (2026, 11), (2026, 12)) AS v(anio, mes)
ON CONFLICT (anio, mes) DO NOTHING;

INSERT INTO asistencia_registro (
    persona_id, contrato_id, fecha, horas_esperadas, horas_trabajadas,
    estado, codigo, minutos_tardanza, minutos_extras_25, minutos_extras_35
)
SELECT
    c.persona_id,
    c.id,
    d::date,
    CASE WHEN EXTRACT(ISODOW FROM d) <= 5 THEN 8 ELSE 0 END,
    CASE
        WHEN EXTRACT(ISODOW FROM d) = 7 THEN 0
        WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 29) = 0 THEN 0
        WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 37) = 0 THEN 0
        ELSE 8
    END,
    CASE
        WHEN EXTRACT(ISODOW FROM d) = 7 THEN 'DESCANSO'
        WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 29) = 0 THEN 'PENDIENTE'
        WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 37) = 0 THEN 'DESCANSO'
        ELSE 'ASISTIO'
    END,
    CASE
        WHEN EXTRACT(ISODOW FROM d) = 7 THEN 'D'
        WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 29) = 0 THEN 'F'
        WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 37) = 0 THEN 'DM'
        ELSE 'A'
    END,
    CASE WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 23) = 0
              AND EXTRACT(ISODOW FROM d) <= 5
              AND ((EXTRACT(DAY FROM d)::int + c.persona_id) % 29) <> 0
              AND ((EXTRACT(DAY FROM d)::int + c.persona_id) % 37) <> 0
         THEN 12 ELSE 0 END,
    CASE WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 17) = 0
              AND EXTRACT(ISODOW FROM d) <= 5
              AND ((EXTRACT(DAY FROM d)::int + c.persona_id) % 29) <> 0
              AND ((EXTRACT(DAY FROM d)::int + c.persona_id) % 37) <> 0
         THEN 60 ELSE 0 END,
    0
FROM contrato c
JOIN persona p ON p.id = c.persona_id
CROSS JOIN LATERAL generate_series(DATE '2026-10-01', DATE '2026-12-31', INTERVAL '1 day') AS d
WHERE p.numero_documento::int BETWEEN 70000001 AND 70000020
  AND c.activo
ON CONFLICT (persona_id, fecha) DO NOTHING;

-- Conceptos variables para una parte de los administrativos
INSERT INTO asistencia_concepto_variable (persona_id, contrato_id, anio, mes, tipo, monto, detalle)
SELECT
    c.persona_id, c.id, 2026, v.mes,
    (ARRAY['COMISION','TRABAJO_NOCTURNO','ASIGNACION_ALIMENTACION'])[1 + (c.persona_id % 3)],
    (ARRAY[120.00, 250.00, 80.00])[1 + (c.persona_id % 3)],
    'Concepto variable generado por el seeder'
FROM contrato c
JOIN persona p ON p.id = c.persona_id
CROSS JOIN (VALUES (10), (11), (12)) AS v(mes)
WHERE p.numero_documento::int BETWEEN 70000001 AND 70000020
  AND (c.persona_id % 4) = 0
  AND c.activo;

-- ---------------------------------------------------------------------------
-- 4. Construcción civil: periodos y tareo
-- ---------------------------------------------------------------------------
INSERT INTO periodo_cc (proyecto_id, fecha_desde, fecha_hasta, nro_semana, estado, cadencia)
SELECT pr.id, v.desde, v.hasta,
       EXTRACT(WEEK FROM v.desde)::int,
       CASE WHEN v.hasta < DATE '2026-12-01' THEN 'CERRADO' ELSE 'BORRADOR' END,
       'MENSUAL'
FROM proyecto pr
CROSS JOIN (VALUES
        (DATE '2026-10-01', DATE '2026-10-31'),
        (DATE '2026-11-01', DATE '2026-11-30'),
        (DATE '2026-12-01', DATE '2026-12-31')
    ) AS v(desde, hasta)
WHERE pr.codigo IN ('0000','2001','2002','2003');

INSERT INTO tareo_cc_dia (
    periodo_id, persona_id, fecha, horas_ord, he60, he100, codigo,
    movilidad, bae, altura, altitud, cota_cero, altas_temp, agua,
    aguas_servidas, nocturno, pisos
)
SELECT
    pc.id,
    c.persona_id,
    d::date,
    CASE
        WHEN EXTRACT(ISODOW FROM d) = 7 THEN 0
        WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 41) = 0 THEN 0
        WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 53) = 0 THEN 0
        WHEN EXTRACT(ISODOW FROM d) = 6 THEN 5.5
        ELSE 8.5
    END,
    CASE WHEN EXTRACT(ISODOW FROM d) <= 6
              AND ((EXTRACT(DAY FROM d)::int + c.persona_id) % 41) <> 0
              AND ((EXTRACT(DAY FROM d)::int + c.persona_id) % 53) <> 0
              AND ((EXTRACT(DAY FROM d)::int + c.persona_id) % 13) = 0 THEN 2 ELSE 0 END,
    CASE WHEN EXTRACT(ISODOW FROM d) <= 6
              AND ((EXTRACT(DAY FROM d)::int + c.persona_id) % 41) <> 0
              AND ((EXTRACT(DAY FROM d)::int + c.persona_id) % 53) <> 0
              AND ((EXTRACT(DAY FROM d)::int + c.persona_id) % 19) = 0 THEN 1.5 ELSE 0 END,
    CASE
        WHEN EXTRACT(ISODOW FROM d) = 7 THEN 'DSC'
        WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 41) = 0 THEN 'F'
        WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 53) = 0 THEN 'DM'
        ELSE 'LAB'
    END,
    TRUE,
    cc.especialidad_bae IS NOT NULL,
    ((EXTRACT(DAY FROM d)::int + c.persona_id) % 11) = 0,
    ((EXTRACT(DAY FROM d)::int + c.persona_id) % 17) = 0,
    ((EXTRACT(DAY FROM d)::int + c.persona_id) % 23) = 0,
    ((EXTRACT(DAY FROM d)::int + c.persona_id) % 29) = 0,
    ((EXTRACT(DAY FROM d)::int + c.persona_id) % 31) = 0,
    ((EXTRACT(DAY FROM d)::int + c.persona_id) % 37) = 0,
    ((EXTRACT(DAY FROM d)::int + c.persona_id) % 43) = 0,
    CASE WHEN ((EXTRACT(DAY FROM d)::int + c.persona_id) % 7) = 0 THEN 5 ELSE 0 END
FROM periodo_cc pc
JOIN contrato_cc cc ON cc.proyecto_id = pc.proyecto_id
JOIN contrato c ON c.id = cc.contrato_id
JOIN persona p ON p.id = c.persona_id
CROSS JOIN LATERAL generate_series(pc.fecha_desde, pc.fecha_hasta, INTERVAL '1 day') AS d
WHERE p.numero_documento::int BETWEEN 70000021 AND 70000060
ON CONFLICT (periodo_id, persona_id, fecha) DO NOTHING;

-- ---------------------------------------------------------------------------
-- 5. Personal operativo en obras (usuarios demo)
-- ---------------------------------------------------------------------------
INSERT INTO usuarios (username, correo, password_hash, rol, activo)
VALUES
    ('residente', 'residente@convecsa.pe', '$2b$10$Ummi/R/Giwc8a30El2jROerG8zn1qQQNEO3QHJ5VD2IZSXRkRGL5S', 'RESIDENTE', TRUE),
    ('supervisor', 'supervisor@convecsa.pe', '$2b$10$Ummi/R/Giwc8a30El2jROerG8zn1qQQNEO3QHJ5VD2IZSXRkRGL5S', 'SUPERVISOR', TRUE),
    ('almacen', 'almacen@convecsa.pe', '$2b$10$Ummi/R/Giwc8a30El2jROerG8zn1qQQNEO3QHJ5VD2IZSXRkRGL5S', 'ALMACEN', TRUE),
    ('soma', 'soma@convecsa.pe', '$2b$10$Ummi/R/Giwc8a30El2jROerG8zn1qQQNEO3QHJ5VD2IZSXRkRGL5S', 'INGENIERO_SOMA', TRUE)
ON CONFLICT (username) DO NOTHING;

INSERT INTO usuario_proyecto (usuario_id, proyecto_id)
SELECT u.id, pr.id
FROM usuarios u
CROSS JOIN proyecto pr
WHERE u.username IN ('residente','supervisor','almacen','soma')
ON CONFLICT (usuario_id, proyecto_id) DO NOTHING;

-- Responsables de obra con personal real del padrón
INSERT INTO proyecto_responsable (proyecto_id, persona_id, rol)
SELECT pr.id, p.id,
       (ARRAY['RESIDENTE','MAESTRO_OBRA','SUPERVISOR_SSOMA'])[1 + (row_number() OVER (PARTITION BY pr.id ORDER BY p.id) - 1)]
FROM proyecto pr
CROSS JOIN LATERAL (
    SELECT id FROM persona
    WHERE numero_documento::int BETWEEN 70000001 AND 70000020
    ORDER BY id
    LIMIT 3
) p
ON CONFLICT DO NOTHING;

COMMIT;
