-- Elimina únicamente los registros de prueba (DNI 90000001–90000040 y periodos SEED-DEMO).
BEGIN;

DELETE FROM asistencia_registro
WHERE persona_id IN (
    SELECT id FROM persona
    WHERE tipo_documento = 'DNI' AND numero_documento ~ '^90000[0-9]{3}$'
);

DELETE FROM tareo_cc_dia
WHERE persona_id IN (
    SELECT id FROM persona
    WHERE tipo_documento = 'DNI' AND numero_documento ~ '^90000[0-9]{3}$'
);

DELETE FROM boleta_pago
WHERE periodo_id IN (SELECT id FROM periodo_nomina WHERE observaciones = 'SEED-DEMO')
   OR persona_id IN (
        SELECT id FROM persona
        WHERE tipo_documento = 'DNI' AND numero_documento ~ '^90000[0-9]{3}$'
    );

DELETE FROM periodo_nomina WHERE observaciones = 'SEED-DEMO';

DELETE FROM contrato_cc
WHERE contrato_id IN (
    SELECT c.id FROM contrato c
    JOIN persona p ON p.id = c.persona_id
    WHERE p.tipo_documento = 'DNI' AND p.numero_documento ~ '^90000[0-9]{3}$'
);

DELETE FROM contrato
WHERE persona_id IN (
    SELECT id FROM persona
    WHERE tipo_documento = 'DNI' AND numero_documento ~ '^90000[0-9]{3}$'
);

DELETE FROM persona
WHERE tipo_documento = 'DNI' AND numero_documento ~ '^90000[0-9]{3}$';

DELETE FROM usuarios
WHERE username IN ('residente.demo', 'supervisor.demo', 'almacen.demo', 'soma.demo');

COMMIT;
