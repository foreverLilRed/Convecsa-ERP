package com.convecsa.erp.nomina.support;

import com.convecsa.erp.contrato.catalogo.CategoriaContrato;
import com.convecsa.erp.contrato.catalogo.RegimenLaboral;
import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.contrato.support.SueldoEnLetras;
import com.convecsa.erp.nomina.catalogo.Afp;
import com.convecsa.erp.nomina.domain.CategoriaConcepto;
import com.convecsa.erp.nomina.domain.CodigoConcepto;
import com.convecsa.erp.nomina.entity.BoletaConcepto;
import com.convecsa.erp.nomina.entity.BoletaPago;
import com.convecsa.erp.nomina.entity.NominaDocumentoConfiguracion;
import com.convecsa.erp.nomina.support.BoletaDualFilas.Celda;
import com.convecsa.erp.persona.entity.Persona;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/**
 * Boleta de pago para personal administrativo (no construcción civil).
 * Usa el formato Dual A4 del cliente: una hoja con copia empleador y copia trabajador,
 * con un set fijo de conceptos que siempre se imprime, aunque el monto sea cero.
 */
@Service
public class BoletaAdminPlantillaService {

    private static final String PLANTILLA = "templates/nominas/boleta-admin-a4.html";
    private static final int DIAS_MES = 30;

    /** Filas fijas de ingreso, en el orden del formato del cliente. */
    private static final List<ConceptoFijo> INGRESOS_FIJOS = List.of(
            ConceptoFijo.de("Remuneración básica", CodigoConcepto.SUELDO_BASICO),
            ConceptoFijo.de("Asignación familiar", CodigoConcepto.ASIG_FAMILIAR),
            ConceptoFijo.de("Movilidad"),
            ConceptoFijo.de("Refrigerio"),
            ConceptoFijo.de("Horas extras"),
            ConceptoFijo.de("Bonif. nocturna"),
            ConceptoFijo.de("Vacaciones truncas"),
            ConceptoFijo.de("Vacaciones"),
            ConceptoFijo.de("Gratificación"),
            ConceptoFijo.de("CTS del periodo"));

    /** Filas fijas de descuento. */
    private static final List<ConceptoFijo> DESCUENTOS_FIJOS = List.of(
            ConceptoFijo.de("AFP aporte obligatorio", CodigoConcepto.APORTE_OBLIG),
            ConceptoFijo.de("Seguro AFP", CodigoConcepto.PRIMA_SEGURO),
            ConceptoFijo.de("Comisión AFP", CodigoConcepto.COMISION_AFP),
            ConceptoFijo.de("ONP", CodigoConcepto.APORTE_ONP),
            ConceptoFijo.de("Renta de 5ta categoría"),
            ConceptoFijo.de("Tardanzas"),
            ConceptoFijo.de("Adelanto"),
            ConceptoFijo.de("Préstamo"),
            ConceptoFijo.de("Descuento sindical"),
            ConceptoFijo.de("Faltas"),
            ConceptoFijo.de("Otros descuentos"));

    /** Filas fijas de aportes del empleador. */
    private static final List<ConceptoFijo> APORTES_FIJOS = List.of(
            ConceptoFijo.de("EsSalud 9%", CodigoConcepto.ESSALUD),
            ConceptoFijo.de("SCTR salud", CodigoConcepto.SCTR_SALUD),
            ConceptoFijo.de("SCTR pensión", CodigoConcepto.SCTR_PENSION),
            ConceptoFijo.de("SENATI"),
            ConceptoFijo.de("Seguro vida ley", CodigoConcepto.VIDA_LEY),
            ConceptoFijo.de("EsSalud + vida", CodigoConcepto.ESSALUD_VIDA));

    public String render(BoletaPago boleta, NominaDocumentoConfiguracion configuracion) {
        return BoletaDualFilas.aplicar(plantilla(), tokens(boleta, configuracion));
    }

    Map<String, String> tokens(BoletaPago boleta, NominaDocumentoConfiguracion configuracion) {
        Persona persona = boleta.getPersona();
        Contrato contrato = boleta.getContrato();
        String apellidos = BoletaDualFilas.text(persona == null ? null : persona.getApellidos());
        String nombres = BoletaDualFilas.text(persona == null ? null : persona.getNombres());
        String nombreCompleto = (apellidos + (nombres.isBlank() ? "" : ", " + nombres)).trim();
        if (nombreCompleto.startsWith(",")) {
            nombreCompleto = nombres;
        }
        Map<String, String> valores = new LinkedHashMap<>();
        valores.put("persona_nombres", nombres);
        valores.put("persona_apellidos", apellidos);
        valores.put("persona_nombre_completo", nombreCompleto);
        valores.put("persona_dni", BoletaDualFilas.text(persona == null ? null : persona.getNumeroDocumento()));
        valores.put("empleador_razon", BoletaDualFilas.escape(
                configuracion == null ? "CONVECSA S.A.C." : configuracion.getRazonSocial()));
        valores.put("empleador_ruc", BoletaDualFilas.escape(
                configuracion == null ? "20601414067" : configuracion.getRuc()));
        valores.put("empleador_domicilio", BoletaDualFilas.escape(configuracion == null
                ? "Calle Van Gogh 345, Urb. San Borja, Lima"
                : configuracion.getDomicilio()));
        valores.put("empleador_representante", BoletaDualFilas.escape(
                configuracion == null ? "" : configuracion.getRepresentante()));
        valores.put("logo_empresa_html", BoletaDualFilas.imagen(
                configuracion == null ? null : configuracion.getLogoDataUrl(), "company-logo"));
        valores.put("logo_marca_texto", configuracion == null
                || configuracion.getLogoDataUrl() == null
                || configuracion.getLogoDataUrl().isBlank()
                ? "CONVECSA"
                : "");
        valores.put("firma_representante_html", BoletaDualFilas.imagen(
                configuracion == null ? null : configuracion.getFirmaDataUrl(), "signature-image"));
        valores.put("periodo_titulo", BoletaDualFilas.escape(periodoTitulo(boleta)));
        valores.put("periodo_mes", BoletaDualFilas.escape(periodoMes(boleta)));
        valores.put("filas_conceptos", filasFijas(boleta));
        valores.put("ficha_col1", fichaCol1(persona, boleta.getAfp(), nombreCompleto));
        valores.put("ficha_col2", fichaCol2(contrato));
        valores.put("ficha_col3", fichaCol3(contrato, boleta.getDiasTrabajados()));
        valores.put("ficha_col4", fichaCol4());
        valores.put("total_haberes", BoletaDualFilas.dinero(boleta.getTotalHaberes()));
        valores.put("total_descuentos", BoletaDualFilas.dinero(boleta.getTotalDescuentos()));
        valores.put("total_aportes", BoletaDualFilas.dinero(boleta.getTotalAportesEmpleador()));
        valores.put("neto", BoletaDualFilas.dinero(boleta.getNeto()));
        valores.put("neto_letras", SueldoEnLetras.de(boleta.getNeto()));
        return valores;
    }

    /**
     * Filas de conceptos: el set fijo del formato del cliente con 0.00 cuando no hay monto,
     * más las filas extra para conceptos con código EXTRA (variables del tareo y manuales).
     */
    static String filasFijas(BoletaPago boleta) {
        return BoletaDualFilas.filasFijas(
                columnaFija(boleta, CategoriaConcepto.HABER, INGRESOS_FIJOS),
                columnaFija(boleta, CategoriaConcepto.DESCUENTO, DESCUENTOS_FIJOS),
                columnaFija(boleta, CategoriaConcepto.APORTE_EMPLEADOR, APORTES_FIJOS));
    }

    private static List<Celda> columnaFija(
            BoletaPago boleta, CategoriaConcepto categoria, List<ConceptoFijo> fijos) {
        Map<CodigoConcepto, BigDecimal> montos = new LinkedHashMap<>();
        List<BoletaConcepto> extras = new ArrayList<>();
        for (BoletaConcepto concepto : boleta.getConceptos()) {
            if (concepto.getCategoria() != categoria || concepto.getCodigo() == null) {
                continue;
            }
            if (concepto.getCodigo() == CodigoConcepto.EXTRA) {
                extras.add(concepto);
                continue;
            }
            montos.merge(concepto.getCodigo(), BoletaDualFilas.monto(concepto.getMonto()), BigDecimal::add);
        }
        List<Celda> celdas = new ArrayList<>();
        for (ConceptoFijo fijo : fijos) {
            BigDecimal monto = BigDecimal.ZERO;
            for (CodigoConcepto codigo : fijo.codigos()) {
                monto = monto.add(montos.getOrDefault(codigo, BigDecimal.ZERO));
            }
            celdas.add(BoletaDualFilas.celda(fijo.label(), monto));
        }
        for (BoletaConcepto extra : extras) {
            celdas.add(BoletaDualFilas.celda(extra.getLabel(), extra.getMonto()));
        }
        return celdas;
    }

    private static String fichaCol1(Persona persona, Afp afp, String nombreCompleto) {
        return BoletaDualFilas.columna(
                BoletaDualFilas.dato("Apellidos y Nombres:", nombreCompleto),
                BoletaDualFilas.dato("Documento:", persona == null ? "" : persona.getNumeroDocumento()),
                BoletaDualFilas.dato("Reg. Pens:", regimenPrevisional(persona, afp)),
                BoletaDualFilas.dato("CUSSP:", persona == null ? "" : persona.getCuspp()));
    }

    private static String fichaCol2(Contrato contrato) {
        CategoriaContrato categoria = contrato == null ? null : contrato.getCategoriaContrato();
        RegimenLaboral regimen = categoria == null ? null : categoria.getRegimenLaboral();
        return BoletaDualFilas.columna(
                BoletaDualFilas.dato("Categoría:", regimen == null ? "" : BoletaDualFilas.text(regimen.getLabel())),
                BoletaDualFilas.dato("Cargo:", contrato == null ? "" : BoletaDualFilas.text(contrato.metadata("cargo"))),
                BoletaDualFilas.dato("Fec. Ingreso:",
                        contrato == null ? "" : BoletaDualFilas.fecha(contrato.getFechaInicio())),
                BoletaDualFilas.dato("Fec. Cese:", fechaCese(contrato)));
    }

    private static String fichaCol3(Contrato contrato, int diasTrabajados) {
        String basico = contrato == null || contrato.getSueldo() == null
                ? ""
                : BoletaDualFilas.dinero(contrato.getSueldo());
        int noEfectivos = Math.max(0, DIAS_MES - diasTrabajados);
        return BoletaDualFilas.columna(
                BoletaDualFilas.dato("Básico:", basico),
                BoletaDualFilas.dato("Días No Efect.:", String.valueOf(noEfectivos)),
                BoletaDualFilas.dato("Hor. Ord.:", String.valueOf(DIAS_MES)),
                BoletaDualFilas.dato("Días computable:", String.valueOf(diasTrabajados)));
    }

    private static String fichaCol4() {
        return BoletaDualFilas.columna(
                BoletaDualFilas.dato("Fec. Inicio Vac:", "-"),
                BoletaDualFilas.dato("Fec. Retorno Vac:", "-"),
                BoletaDualFilas.dato("H. Extra 25%:", "-"),
                BoletaDualFilas.dato("H. Extra 35%:", "-"));
    }

    private static String fechaCese(Contrato contrato) {
        if (contrato == null) {
            return "";
        }
        if (contrato.getFechaFin() != null) {
            return BoletaDualFilas.fecha(contrato.getFechaFin());
        }
        if (!contrato.isActivo() && contrato.getFechaCorte() != null) {
            return BoletaDualFilas.fecha(contrato.getFechaCorte());
        }
        return "";
    }

    private static String regimenPrevisional(Persona persona, Afp afp) {
        if (persona != null && persona.getPension() != null && !persona.getPension().isBlank()) {
            return persona.getPension();
        }
        if (afp == null) {
            return "";
        }
        if (afp.isEsOnp()) {
            return "ONP";
        }
        return BoletaDualFilas.text(afp.getLabel());
    }

    private static String periodoTitulo(BoletaPago boleta) {
        if (boleta.getPeriodo() == null) {
            return "";
        }
        int anio = boleta.getPeriodo().getAnio();
        int mes = boleta.getPeriodo().getMes();
        if (mes < 1 || mes > 12) {
            return String.valueOf(anio);
        }
        return "01/" + String.format("%02d", mes) + "/" + anio
                + " AL "
                + java.time.YearMonth.of(anio, mes).lengthOfMonth() + "/" + String.format("%02d", mes) + "/" + anio;
    }

    private static String periodoMes(BoletaPago boleta) {
        if (boleta.getPeriodo() == null) {
            return "";
        }
        return BoletaDualFilas.mesLargo(boleta.getPeriodo().getMes()).toUpperCase(Locale.ROOT)
                + " " + boleta.getPeriodo().getAnio();
    }

    private static String plantilla() {
        try {
            return new ClassPathResource(PLANTILLA).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("No se encontró la plantilla de boleta administrativa", ex);
        }
    }

    /**
     * Fila fija de la boleta. Si la lista de códigos está vacía, la fila existe
     * solo como etiqueta y siempre se imprime en 0.00.
     */
    private record ConceptoFijo(String label, List<CodigoConcepto> codigos) {

        static ConceptoFijo de(String label, CodigoConcepto... codigos) {
            return new ConceptoFijo(label, List.of(codigos));
        }
    }
}
