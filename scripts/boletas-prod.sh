# Genera las boletas del seeder en producción

Las boletas **no se insertan por SQL**: se generan llamando a los endpoints reales del
backend, para que usen el motor de cálculo (`CalculoNominaService` y `CalculoNominaCcService`)
y los conceptos queden consistentes con los totales.

## Requisito previo

Producción debe correr una imagen que incluya:

- `POST /api/gestion-humana/nominas/periodos/{id}/generar` sin crear boletas para contratos de
  construcción civil (fix aplicado después del seeder).
- `POST /api/proyectos/{id}/periodos/{periodoId}/liquidar` para la planilla RCC.

Si el endpoint `/generar` devuelve 400 con un mensaje de "contratos activos", la imagen es
anterior y hay que desplegar primero.

## Ejecución

El script pide las credenciales por variable de entorno.

```bash
BASE=https://convecsa-preview-backend.atereal.com

# 1. Token
TOKEN=$(curl -s -X POST "$BASE/api/auth/login" \
  -H 'Content-Type: application/json' \
  -d '{"username":"superadmin","password":"Convecsa2026!"}' | jq -r .token)

# 2. Boletas de nómina administrativa (periodos 10, 11 y 12 de 2026)
for MES in 10 11 12; do
  ID=$(curl -s "$BASE/api/gestion-humana/nominas/periodos" -H "Authorization: Bearer $TOKEN" \
       | jq -r ".content[] | select(.anio==2026 and .mes==$MES) | .id")
  echo "Generando nómina $MES (periodo $ID)"
  curl -s -X POST "$BASE/api/gestion-humana/nominas/periodos/$ID/generar" \
    -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{}'
  echo
done

# 3. Planilla RCC por obra y periodo
for OBRA in $(curl -s "$BASE/api/proyectos" -H "Authorization: Bearer $TOKEN" \
              | jq -r '.[] | select(.codigo=="0000" or .codigo=="2001" or .codigo=="2002" or .codigo=="2003") | .id'); do
  for PID in $(curl -s "$BASE/api/proyectos/$OBRA/periodos" -H "Authorization: Bearer $TOKEN" \
               | jq -r '.[] | select(.estado=="BORRADOR") | .id'); do
    echo "Liquidando obra $OBRA periodo $PID"
    curl -s -X POST "$BASE/api/proyectos/$OBRA/periodos/$PID/liquidar" \
      -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{}'
    echo
  done
done
```

## Verificación

```bash
docker exec convecsa-erp-postgres-1 psql -U convecsa -d convecsa -c "
  SELECT
    (SELECT count(*) FROM boleta_pago) AS boletas_admin,
    (SELECT count(*) FROM boleta_concepto) AS conceptos_admin,
    (SELECT count(*) FROM boleta_cc) AS boletas_rcc,
    (SELECT count(*) FROM boleta_cc_concepto) AS conceptos_rcc"
```

Esperado: alrededor de 20 boletas administrativas por mes de los periodos en borrador,
y boletas RCC por cada obrero de cada obra.

## Notas

- Si un periodo ya tiene boletas, el endpoint no las duplica.
- Los conceptos con origen `CALCULADO` los genera el motor al liquidar; no se editan a mano.
- Los periodos quedan en `BORRADOR` para poder revisarlos antes de cerrar.
