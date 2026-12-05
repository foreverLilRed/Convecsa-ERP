-- Límites de horas extras en construcción civil (D.S. 003-97-TR y Ley 27321).
-- Primeras horas al 60%; el excedente al 100%. El tope diario evita sobretiempos
-- desmedidos que el legislador no permite pagar sin autorización.
ALTER TABLE cc_parametro_anual
    ADD COLUMN he60_limite_horas NUMERIC(5, 2) NOT NULL DEFAULT 2.00,
    ADD COLUMN he_tope_dia NUMERIC(5, 2) NOT NULL DEFAULT 4.00;

ALTER TABLE cc_parametro_anual
    ADD CONSTRAINT ck_cc_he_topes
    CHECK (he60_limite_horas >= 0 AND he_tope_dia >= he60_limite_horas);
