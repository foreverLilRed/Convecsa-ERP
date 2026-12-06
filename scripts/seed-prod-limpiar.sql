-- Borra TODOS los datos operativos de personas y planilla.
-- Uso previsto: PRODUCCION, una sola vez, antes de cargar scripts/seed-prod.sql.
--
-- NO borra catálogos ni configuración:
--   afp, afp_tasa, categoria_contrato, regimen_laboral, plantillas_contrato,
--   plantillas_boleta, plantillas_onboarding, cc_parametro_anual, nomina_configuracion,
--   nomina_documento_configuracion, flyway_schema_history, catalogo_maestro.
--
-- Antes de ejecutar, haga el respaldo:
--   docker exec convecsa-erp-postgres-1 pg_dump -U convecsa -d convecsa -Fc > backup-pre-seed.dump
--
-- Ejecución:
--   docker exec -i convecsa-erp-postgres-1 psql -U convecsa -d convecsa -v ON_ERROR_STOP=1 < scripts/seed-prod-limpiar.sql

BEGIN;

-- 1. Dependencias RESTRICT de contrato y persona (nivel más profundo)
DELETE FROM adenda;
DELETE FROM asistencia_concepto_variable;
DELETE FROM generaciones_onboarding;
DELETE FROM vacacion_solicitud;
DELETE FROM ceses;

-- 2. Consolidado y nómina
DELETE FROM consolidado_cc_concepto;
DELETE FROM consolidado_cc;
DELETE FROM boleta_concepto;
DELETE FROM boleta_envio_correo;
DELETE FROM boleta_pago;
DELETE FROM renta_quinta_categoria;
DELETE FROM periodo_nomina;

-- 3. Planilla de construcción civil
DELETE FROM boleta_cc_concepto;
DELETE FROM boleta_cc_envio_correo;
DELETE FROM boleta_cc;
DELETE FROM tareo_cc_dia;
DELETE FROM destacamento_cc;
DELETE FROM periodo_cc;

-- 4. Asistencia
DELETE FROM asistencia_registro;

-- 5. Personal en obra
DELETE FROM cuadrilla_miembro;
DELETE FROM cuadrilla_obra;
DELETE FROM evaluacion_desempeno;
DELETE FROM proyecto_responsable;
DELETE FROM usuario_proyecto;

-- 6. SOMA ligado a persona
DELETE FROM soma_petar_trabajador;
DELETE FROM soma_capacitacion_asistente;
DELETE FROM soma_charla_asistente;
DELETE FROM soma_comite_miembro;
DELETE FROM soma_emo_examen;
DELETE FROM soma_entrega_epp_item;
DELETE FROM soma_entrega_epp;
DELETE FROM soma_sctr_nomina;

-- 7. Onboarding y enlaces
DELETE FROM persona_link_invitado;
DELETE FROM recibo_honorario;

-- 8. Contratos y personas
DELETE FROM contrato;
DELETE FROM persona;

COMMIT;
