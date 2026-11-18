ALTER TABLE asistencia_registro
    ALTER COLUMN codigo DROP DEFAULT;

ALTER TABLE tareo_cc_dia
    ALTER COLUMN codigo DROP DEFAULT;

ALTER TABLE tareo_cc_dia
    DROP CONSTRAINT ck_tareo_cc_codigo;

ALTER TABLE tareo_cc_dia
    ADD CONSTRAINT ck_tareo_cc_codigo CHECK (codigo IN ('LAB', 'F', 'DSC', 'FE', 'DM', 'LIC', 'SM'));
