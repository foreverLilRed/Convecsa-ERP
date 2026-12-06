# Seeder de producción

Reemplaza los datos operativos de producción por un juego de datos realista: 60 personas con nombres peruanos, 20 administrativas y 40 obreros de construcción civil, con contratos, asistencia, tareo y periodos.

Los datos generados se identifican por el rango de DNI **70000001–70000060** y correos `@convecsa.pe`.

## Antes de empezar

Los dos scripts borran y recrean datos. Ejecute el respaldo primero.

```bash
# Respaldo completo en formato custom, dentro del servidor
ssh ubuntu@51.222.13.100 \
  'docker exec convecsa-erp-postgres-1 pg_dump -U convecsa -d convecsa -Fc -f /tmp/backup-pre-seed.dump'

# Copia del respaldo a su máquina
scp ubuntu@51.222.13.100:/tmp/backup-pre-seed.dump ./backup-pre-seed.dump
```

Verifique que el archivo pesa algo razonable (no 0 bytes) antes de continuar.

## Qué borra y qué conserva

`seed-prod-limpiar.sql` borra todos los datos ligados a personas y planilla: personas, contratos, contratos CC, asistencia, tareo, periodos de nómina y CC, boletas, adendas, vacaciones, evaluaciones, cuadrillas, enlaces de invitado, recibos, y los registros SOMA asociados a personas.

**No toca** los catálogos ni la configuración: `afp`, `afp_tasa`, `categoria_contrato`, `regimen_laboral`, `plantillas_contrato`, `plantillas_boleta`, `plantillas_onboarding`, `cc_parametro_anual`, `nomina_configuracion`, `nomina_documento_configuracion`, `flyway_schema_history`, `catalogo_maestro`, ni las obras (`proyecto`) ni el usuario `superadmin`.

## Ejecución en producción

Los scripts se envían al contenedor por `stdin`, sin necesidad de copiarlos al servidor.

```bash
# 1. Limpiar
ssh ubuntu@51.222.13.100 \
  'docker exec -i convecsa-erp-postgres-1 psql -U convecsa -d convecsa -v ON_ERROR_STOP=1' \
  < scripts/seed-prod-limpiar.sql

# 2. Cargar datos
ssh ubuntu@51.222.13.100 \
  'docker exec -i convecsa-erp-postgres-1 psql -U convecsa -d convecsa -v ON_ERROR_STOP=1' \
  < scripts/seed-prod.sql
```

Ambos corren dentro de una transacción: si algo falla, no queda nada a medio cargar.

## Verificación después de cargar

```bash
ssh ubuntu@51.222.13.100 \
  'docker exec convecsa-erp-postgres-1 psql -U convecsa -d convecsa -c "
     SELECT
       (SELECT count(*) FROM persona) AS personas,
       (SELECT count(*) FROM contrato) AS contratos,
       (SELECT count(*) FROM contrato_cc) AS contratos_cc,
       (SELECT count(*) FROM asistencia_registro) AS asistencias,
       (SELECT count(*) FROM tareo_cc_dia) AS tareo,
       (SELECT count(*) FROM periodo_cc) AS periodos_cc,
       (SELECT count(*) FROM usuarios) AS usuarios"'
```

Esperado: 60 personas, 60 contratos, 40 contratos CC, asistencias sobre los administrativos en tres meses, tareo sobre los obreros, 12 periodos CC (4 obras × 3 meses) y 5 usuarios (superadmin más los cuatro de demostración).

Luego abra `https://convecsa-preview.atereal.com/gestion-humana/personal` y revise dos o tres fichas 360.

## Cómo revertir

```bash
# Subir el respaldo al servidor, si lo tenía en local
scp ./backup-pre-seed.dump ubuntu@51.222.13.100:/tmp/backup-pre-seed.dump

# Restaurar
ssh ubuntu@51.222.13.100 \
  'docker exec -i convecsa-erp-postgres-1 pg_restore -U convecsa -d convecsa --clean --if-exists' \
  < backup-pre-seed.dump
```

La restauración reemplaza el contenido actual por el del respaldo.

## Borrar solo lo generado

Si quiere quitar únicamente los datos del seeder y conservar lo demás:

```sql
DELETE FROM persona WHERE numero_documento BETWEEN '70000001' AND '70000060';
DELETE FROM periodo_nomina WHERE anio = 2026 AND mes IN (10, 11, 12);
DELETE FROM periodo_cc WHERE fecha_desde >= DATE '2026-10-01';
DELETE FROM usuarios WHERE username IN ('residente','supervisor','almacen','soma');
```

Los contratos, contratos CC, asistencia, tareo y cuentas bancarias se van en cascada con la persona.

## Notas

- Los cuatro usuarios de demostración usan la contraseña `Convecsa2026!`.
- Este seeder **no** se ejecuta automáticamente en los despliegues. Es manual y a demanda.
- Para desarrollo local siga usando `scripts/seed-demo.sql` y `scripts/seed-demo-limpiar.sql`.
