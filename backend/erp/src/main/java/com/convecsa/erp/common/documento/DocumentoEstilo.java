package com.convecsa.erp.common.documento;

public final class DocumentoEstilo {

    public static final String ESTILO_BASE = """
            <style id="documento-estilo-base">
            @page { size: A4 portrait; margin: 0; }
            .pg, .page, .page-wrap, .wrap, .sheet-wrapper {
              border-radius: 12px;
              padding: 18mm 20mm 15mm;
              box-sizing: border-box;
            }
            .page-inner { padding: 18mm 20mm 15mm; box-sizing: border-box; }
            .page-wrap > .doc-card { padding: 0; border-radius: 12px; }
            .doc-card, table.sheet { border-radius: 12px; }
            .doc-hdr {
              display: flex;
              flex-direction: column;
              gap: 4mm;
              border-bottom: 2px solid #0052CC;
              padding-bottom: 4mm;
              margin-bottom: 8mm;
              font-family: Arial, Helvetica, sans-serif;
              color: #1e293b;
            }
            .doc-hdr-row {
              display: flex;
              align-items: center;
              gap: 6mm;
            }
            .doc-hdr-logo, .doc-hdr-row img, .doc-hdr-row .company-logo {
              max-height: 18mm;
              max-width: 48mm;
              object-fit: contain;
            }
            .doc-hdr-empresa {
              display: flex;
              flex-direction: column;
              gap: 1mm;
              font-size: 9pt;
              color: #475569;
            }
            .doc-hdr-empresa strong {
              font-size: 12pt;
              color: #0052CC;
              letter-spacing: .04em;
              text-transform: uppercase;
            }
            .doc-hdr-titulo {
              margin: 0;
              text-align: center;
              font-size: 13pt;
              font-weight: 800;
              letter-spacing: .06em;
              text-transform: uppercase;
              color: #0052CC;
            }
            .doc-hdr-sub {
              margin: 1mm 0 0;
              text-align: center;
              font-size: 8pt;
              color: #64748b;
            }
            .doc-hdr.doc-hdr-compact {
              gap: 1.5mm;
              padding-bottom: 2mm;
              margin-bottom: 2mm;
            }
            .doc-hdr.doc-hdr-compact .doc-hdr-titulo { font-size: 9pt; letter-spacing: .04em; }
            .doc-hdr.doc-hdr-compact .doc-hdr-empresa { font-size: 6.8pt; }
            .doc-hdr.doc-hdr-compact .doc-hdr-empresa strong { font-size: 8.5pt; }
            .doc-hdr.doc-hdr-compact img, .doc-hdr.doc-hdr-compact .company-logo {
              max-height: 10mm;
              max-width: 28mm;
            }
            </style>
            """;

    private DocumentoEstilo() {
    }

    public static String encabezado(String logoSrc, String razon, String ruc, String domicilio, String titulo) {
        return encabezado(logoSrc, razon, ruc, domicilio, titulo, null);
    }

    public static String encabezado(
            String logoSrc, String razon, String ruc, String domicilio, String titulo, String subtitulo) {
        String logo = logoSrc == null || logoSrc.isBlank()
                ? ""
                : "<img class=\"doc-hdr-logo\" src=\"" + logoSrc + "\" alt=\"Logo\" />";
        String sub = subtitulo == null || subtitulo.isBlank()
                ? ""
                : "<p class=\"doc-hdr-sub\">" + subtitulo + "</p>";
        return """
                <header class="doc-hdr">
                  <div class="doc-hdr-row">%s<div class="doc-hdr-empresa"><strong>%s</strong><span>RUC %s</span><span>%s</span></div></div>
                  <h1 class="doc-hdr-titulo">%s</h1>%s
                </header>
                """.formatted(logo, texto(razon), texto(ruc), texto(domicilio), texto(titulo), sub);
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }
}
