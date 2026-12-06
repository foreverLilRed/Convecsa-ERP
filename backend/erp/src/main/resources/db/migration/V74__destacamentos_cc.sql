-- Destacamento temporal de obreros a otra obra, amparado en la cláusula del
-- contrato que permite desplazar al trabajador a cualquier parte del país.
-- El contrato conserva su obra base; el destacamento agrega una obra destino
-- con vigencia propia y genera un anexo firmado por el trabajador.
CREATE TABLE destacamento_cc (
    id                BIGSERIAL PRIMARY KEY,
    contrato_id       BIGINT        NOT NULL REFERENCES contrato (id) ON DELETE CASCADE,
    proyecto_id       BIGINT        NOT NULL REFERENCES proyecto (id),
    fecha_desde       DATE          NOT NULL,
    fecha_hasta       DATE          NOT NULL,
    motivo            VARCHAR(500)  NOT NULL,
    centro_costo      VARCHAR(40),
    categoria_obrera  VARCHAR(20),
    plantilla_id      BIGINT        REFERENCES plantillas_contrato (id),
    fecha_emision     DATE          NOT NULL,
    ciudad_emision    VARCHAR(80),
    metadata          JSONB         NOT NULL DEFAULT '{}'::jsonb,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_destacamento_fechas CHECK (fecha_hasta >= fecha_desde),
    CONSTRAINT ck_destacamento_categoria
        CHECK (categoria_obrera IS NULL OR categoria_obrera IN ('OPERARIO', 'OFICIAL', 'PEON'))
);

CREATE INDEX ix_destacamento_contrato ON destacamento_cc (contrato_id, fecha_desde);
CREATE INDEX ix_destacamento_proyecto ON destacamento_cc (proyecto_id, fecha_desde, fecha_hasta);

ALTER TABLE plantillas_contrato DROP CONSTRAINT ck_plantillas_contrato_uso;
ALTER TABLE plantillas_contrato
    ADD CONSTRAINT ck_plantillas_contrato_uso
    CHECK (uso IN ('CONTRATO', 'ADENDA', 'DESTACAMENTO'));

INSERT INTO plantillas_contrato (codigo, nombre, uso, plantilla, metadata)
VALUES (
    'DESTACAMENTO_OBRA',
    'Anexo de destacamento a otra obra',
    'DESTACAMENTO',
    $html$<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8"/>
  <title>Anexo de destacamento - {{trabajador_nombres}} {{trabajador_apellidos}}</title>
  <style>
    @page { size: A4 portrait; margin: 0; }
    * { box-sizing: border-box; }
    body {
      font-family: Arial, Helvetica, sans-serif;
      font-size: 10.5pt;
      line-height: 1.55;
      color: #1e293b;
      background: #f1f5f9;
      margin: 0;
    }
    .page {
      width: 210mm;
      min-height: 297mm;
      margin: 0 auto;
      padding: 18mm 20mm 15mm;
      background: #fff;
    }
    h1 {
      font-size: 13pt;
      text-align: center;
      letter-spacing: .06em;
      text-transform: uppercase;
      color: #0052cc;
      margin: 0 0 10mm;
    }
    p { margin: 0 0 5mm; text-align: justify; }
    table { width: 100%; border-collapse: collapse; margin: 0 0 8mm; }
    th, td { border: 1px solid #cbd5e1; padding: 2.5mm 3mm; text-align: left; font-size: 10pt; }
    th { background: #f1f5f9; width: 40%; font-weight: 700; }
    .firma { margin-top: 22mm; display: flex; justify-content: space-between; gap: 20mm; }
    .firma div { flex: 1; border-top: 1px solid #94a3b8; padding-top: 2mm; text-align: center; font-size: 9pt; }
  </style>
</head>
<body>
<main class="page">
  <h1>Anexo de destacamento</h1>
  <p>
    En {{ciudad_firma}}, a {{fecha_firma}}, <strong>{{empleador_razon}}</strong>, con RUC
    {{empleador_ruc}}, y el trabajador <strong>{{trabajador_nombres}} {{trabajador_apellidos}}</strong>,
    identificado con {{trabajador_tipo_documento}} N.° {{trabajador_numero_documento}}, acuerdan el
    siguiente anexo al contrato de trabajo vigente, en ejercicio de la cláusula de desplazamiento
    geográfico pactada.
  </p>
  <table>
    <tr><th>Obra de origen</th><td>{{obra_origen}}</td></tr>
    <tr><th>Obra de destino</th><td>{{obra_destino}}</td></tr>
    <tr><th>Desde</th><td>{{destacamento_desde}}</td></tr>
    <tr><th>Hasta</th><td>{{destacamento_hasta}}</td></tr>
    <tr><th>Cargo</th><td>{{cargo}}</td></tr>
    <tr><th>Motivo</th><td>{{motivo_destacamento}}</td></tr>
  </table>
  <p>
    Durante el periodo indicado el trabajador prestará servicios en la obra de destino, manteniendo
    su remuneración, categoría y demás condiciones del contrato principal. Al término del
    destacamento reanudará sus labores en la obra de origen, salvo nuevo acuerdo escrito.
  </p>
  <div class="firma">
    <div>Empleador<br/>{{empleador_razon}}</div>
    <div>Trabajador<br/>{{trabajador_nombres}} {{trabajador_apellidos}}</div>
  </div>
</main>
</body>
</html>$html$,
    '[]'::jsonb
)
ON CONFLICT (codigo) DO NOTHING;
