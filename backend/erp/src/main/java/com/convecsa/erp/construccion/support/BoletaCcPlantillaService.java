package com.convecsa.erp.construccion.support;

import com.convecsa.erp.construccion.domain.CategoriaObrera;
import com.convecsa.erp.construccion.domain.CodigoConceptoCc;
import com.convecsa.erp.construccion.domain.CodigoTareoCc;
import com.convecsa.erp.construccion.entity.BoletaCc;
import com.convecsa.erp.construccion.entity.BoletaCcConcepto;
import com.convecsa.erp.construccion.entity.ContratoCc;
import com.convecsa.erp.construccion.entity.PeriodoCc;
import com.convecsa.erp.construccion.entity.TareoCcDia;
import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.contrato.support.SueldoEnLetras;
import com.convecsa.erp.nomina.domain.CategoriaConcepto;
import com.convecsa.erp.nomina.entity.NominaDocumentoConfiguracion;
import com.convecsa.erp.nomina.support.BoletaDualFilas;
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

@Service
public class BoletaCcPlantillaService {

    private static final String PLANTILLA = "templates/nominas/boleta-rcc-a4.html";

    /**
     * Filas fijas de la boleta RCC, en el orden del formato del cliente.
     * Cada concepto agrupa uno o más códigos calculados; si ninguno tiene monto se imprime 0.00.
     */
    private static final List<ConceptoFijo> INGRESOS_FIJOS = List.of(
            ConceptoFijo.de("Remuneración básica", CodigoConceptoCc.JORNAL_BASICO),
            ConceptoFijo.de("Asignación escolar", CodigoConceptoCc.ESCOLARIDAD),
            ConceptoFijo.de("Dominical/Feriado", CodigoConceptoCc.DOMINICAL, CodigoConceptoCc.REM_FERIADO),
            ConceptoFijo.de("Descanso médico"),
            ConceptoFijo.de("BUC", CodigoConceptoCc.BUC),
            ConceptoFijo.de("Movilidad", CodigoConceptoCc.MOVILIDAD),
            ConceptoFijo.de("H. Extra 60%", CodigoConceptoCc.HE_60),
            ConceptoFijo.de("H. Extra 100%", CodigoConceptoCc.HE_100),
            ConceptoFijo.de("Gratificación", CodigoConceptoCc.GRATIFICACION),
            ConceptoFijo.de("Vacaciones", CodigoConceptoCc.VACACIONES_10),
            ConceptoFijo.de("Indemnización CTS", CodigoConceptoCc.CTS_15),
            ConceptoFijo.de("Bonif. Ley 29351", CodigoConceptoCc.BONIF_LEY_29351),
            ConceptoFijo.de("Indemnización horas extras", CodigoConceptoCc.INDEMNIZACION_HE),
            ConceptoFijo.de("Bono productividad"),
            ConceptoFijo.de("Bonif. altura", CodigoConceptoCc.ALTURA),
            ConceptoFijo.de("BAE", CodigoConceptoCc.BAE));

    private static final List<ConceptoFijo> DESCUENTOS_FIJOS = List.of(
            ConceptoFijo.de("AFP aporte obligatorio", CodigoConceptoCc.APORTE_AFP),
            ConceptoFijo.de("AFP prima seguro", CodigoConceptoCc.PRIMA_AFP),
            ConceptoFijo.de("AFP comisión mixta/flujo", CodigoConceptoCc.COMISION_AFP),
            ConceptoFijo.de("AFP aporte complementario"),
            ConceptoFijo.de("ONP", CodigoConceptoCc.ONP),
            ConceptoFijo.de("CONAFOVICER", CodigoConceptoCc.CONAFOVICER),
            ConceptoFijo.de("Renta de 5ta categoría", CodigoConceptoCc.RENTA_5TA),
            ConceptoFijo.de("Cuota sindical", CodigoConceptoCc.CUOTA_SINDICAL),
            ConceptoFijo.de("Adelanto de sueldo"));

    private static final List<ConceptoFijo> APORTES_FIJOS = List.of(
            ConceptoFijo.de("EsSalud 9%", CodigoConceptoCc.ESSALUD),
            ConceptoFijo.de("SCTR salud", CodigoConceptoCc.SCTR_SALUD),
            ConceptoFijo.de("SCTR pensión", CodigoConceptoCc.SCTR_PENSION),
            ConceptoFijo.de("Seguro vida ley"),
            ConceptoFijo.de("EsSalud + vida"));

    public String render(
            BoletaCc boleta,
            NominaDocumentoConfiguracion configuracion,
            List<TareoCcDia> dias,
            BigDecimal tarifaDia,
            BigDecimal tarifaHora) {
        return BoletaDualFilas.aplicar(plantilla(), tokens(boleta, configuracion, dias, tarifaDia, tarifaHora));
    }

    Map<String, String> tokens(
            BoletaCc boleta,
            NominaDocumentoConfiguracion configuracion,
            List<TareoCcDia> dias,
            BigDecimal tarifaDia,
            BigDecimal tarifaHora) {
        Persona persona = boleta.getPersona();
        Contrato contrato = boleta.getContrato();
        PeriodoCc periodo = boleta.getPeriodo();
        ContratoCc contratoCc = contrato == null ? null : contrato.getConstruccionCivil();
        String apellidos = BoletaDualFilas.text(persona == null ? null : persona.getApellidos());
        String nombres = BoletaDualFilas.text(persona == null ? null : persona.getNombres());
        String nombreCompleto = (apellidos + (nombres.isBlank() ? "" : ", " + nombres)).trim();
        if (nombreCompleto.startsWith(",")) {
            nombreCompleto = nombres;
        }
        ResumenTareo tareo = resumir(dias);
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
        valores.put("firma_representante_html", BoletaDualFilas.imagen(
                configuracion == null ? null : configuracion.getFirmaDataUrl(), "signature-image"));
        valores.put("periodo_titulo", BoletaDualFilas.escape(periodoTitulo(periodo)));
        valores.put("periodo_mes", BoletaDualFilas.escape(periodoMes(periodo)));
        valores.put("logo_marca_texto", configuracion == null
                || configuracion.getLogoDataUrl() == null
                || configuracion.getLogoDataUrl().isBlank()
                ? "CONVECSA"
                : "");
        valores.put("obra", BoletaDualFilas.text(contratoCc == null || contratoCc.getProyecto() == null
                ? ""
                : contratoCc.getProyecto().getNombre()));
        valores.put("filas_conceptos", filasFijas(boleta));
        valores.put("ficha_col1", fichaCol1(persona, nombreCompleto, contratoCc));
        valores.put("ficha_col2", fichaCol2(contrato, contratoCc));
        valores.put("ficha_col3", fichaCol3(tarifaDia, tareo));
        valores.put("ficha_col4", fichaCol4(tareo));
        valores.put("total_haberes", BoletaDualFilas.dinero(boleta.getTotalHaberes()));
        valores.put("total_descuentos", BoletaDualFilas.dinero(boleta.getTotalDescuentos()));
        valores.put("total_aportes", BoletaDualFilas.dinero(boleta.getTotalAportesEmpleador()));
        valores.put("neto", BoletaDualFilas.dinero(boleta.getNeto()));
        valores.put("neto_letras", SueldoEnLetras.de(boleta.getNeto()));
        return valores;
    }

    private static String fichaCol1(Persona persona, String nombreCompleto, ContratoCc contratoCc) {
        String obra = contratoCc == null || contratoCc.getProyecto() == null
                ? ""
                : contratoCc.getProyecto().getNombre();
        return BoletaDualFilas.columna(
                BoletaDualFilas.dato("Apellidos y Nombres:", nombreCompleto),
                BoletaDualFilas.dato("Documento:", persona == null ? "" : persona.getNumeroDocumento()),
                BoletaDualFilas.dato("Reg. Pens:", persona == null ? "" : persona.getPension()),
                BoletaDualFilas.dato("CUSSP:", persona == null ? "" : persona.getCuspp()),
                BoletaDualFilas.dato("Obra:", obra));
    }

    private static String fichaCol2(Contrato contrato, ContratoCc contratoCc) {
        String categoria = contratoCc == null ? "" : etiqueta(contratoCc.getCategoria());
        String cargo = contrato == null ? "" : BoletaDualFilas.text(contrato.metadata("cargo"));
        return BoletaDualFilas.columna(
                BoletaDualFilas.dato("Categoría:", categoria),
                BoletaDualFilas.dato("Cargo:", cargo),
                BoletaDualFilas.dato("Fec. Ingreso:",
                        contrato == null ? "" : BoletaDualFilas.fecha(contrato.getFechaInicio())),
                BoletaDualFilas.dato("Fec. Cese:", fechaCese(contrato)));
    }

    private static String fichaCol3(BigDecimal tarifaDia, ResumenTareo tareo) {
        return BoletaDualFilas.columna(
                BoletaDualFilas.dato("Básico:", BoletaDualFilas.tieneMonto(tarifaDia)
                        ? BoletaDualFilas.dinero(tarifaDia)
                        : ""),
                BoletaDualFilas.dato("Días D Medico:", tareo.diasMedicos > 0
                        ? String.valueOf(tareo.diasMedicos)
                        : ""),
                BoletaDualFilas.dato("Hor. Ord.:", BoletaDualFilas.tieneMonto(tareo.horasOrd)
                        ? BoletaDualFilas.horas(tareo.horasOrd)
                        : ""),
                BoletaDualFilas.dato("Días computable:", tareo.conTareo
                        ? String.valueOf(tareo.diasLaborados)
                        : ""));
    }

    private static String fichaCol4(ResumenTareo tareo) {
        return BoletaDualFilas.columna(
                BoletaDualFilas.dato("Fec. Inicio Vac:", "-"),
                BoletaDualFilas.dato("Fec. Retorno Vac:", "-"),
                BoletaDualFilas.dato("H. Extra 60%:", BoletaDualFilas.horas(tareo.he60)),
                BoletaDualFilas.dato("H. Extra 100%:", BoletaDualFilas.horas(tareo.he100)));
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

    private static String periodoTitulo(PeriodoCc periodo) {
        if (periodo == null || periodo.getFechaDesde() == null || periodo.getFechaHasta() == null) {
            return "";
        }
        return BoletaDualFilas.fecha(periodo.getFechaDesde())
                + " AL "
                + BoletaDualFilas.fecha(periodo.getFechaHasta());
    }

    private static String etiqueta(CategoriaObrera categoria) {
        if (categoria == null) {
            return "";
        }
        String nombre = categoria.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(nombre.charAt(0)) + nombre.substring(1);
    }

    private static List<Celda> celdas(BoletaCc boleta, CategoriaConcepto categoria) {
        List<Celda> celdas = new ArrayList<>();
        for (BoletaCcConcepto concepto : boleta.getConceptos()) {
            if (concepto.getCategoria() != categoria) {
                continue;
            }
            celdas.add(new Celda(concepto.getLabel(), BoletaDualFilas.dinero(concepto.getMonto())));
        }
        return celdas;
    }

    /**
     * Filas de conceptos de la boleta RCC: el set fijo del formato del cliente,
     * con 0.00 cuando no hay monto, más las filas extra para conceptos que no
     * están en el set (reintegros, descuentos manuales, fondo de capacitación).
     */
    static String filasFijas(BoletaCc boleta) {
        return BoletaDualFilas.filasFijas(
                columnaFija(boleta, CategoriaConcepto.HABER, INGRESOS_FIJOS),
                columnaFija(boleta, CategoriaConcepto.DESCUENTO, DESCUENTOS_FIJOS),
                columnaFija(boleta, CategoriaConcepto.APORTE_EMPLEADOR, APORTES_FIJOS));
    }

    private static List<Celda> columnaFija(
            BoletaCc boleta, CategoriaConcepto categoria, List<ConceptoFijo> fijos) {
        Map<CodigoConceptoCc, BigDecimal> montos = new LinkedHashMap<>();
        for (BoletaCcConcepto concepto : boleta.getConceptos()) {
            if (concepto.getCategoria() != categoria || concepto.getCodigo() == null) {
                continue;
            }
            montos.merge(concepto.getCodigo(), BoletaDualFilas.monto(concepto.getMonto()), BigDecimal::add);
        }
        List<Celda> celdas = new ArrayList<>();
        for (ConceptoFijo fijo : fijos) {
            BigDecimal monto = BigDecimal.ZERO;
            for (CodigoConceptoCc codigo : fijo.codigos()) {
                monto = monto.add(montos.getOrDefault(codigo, BigDecimal.ZERO));
            }
            boolean consumido = fijo.codigos().stream().anyMatch(montos::containsKey);
            celdas.add(BoletaDualFilas.celda(fijo.label(), monto));
            if (consumido) {
                for (CodigoConceptoCc codigo : fijo.codigos()) {
                    montos.remove(codigo);
                }
            }
        }
        for (BoletaCcConcepto concepto : boleta.getConceptos()) {
            if (concepto.getCategoria() != categoria || concepto.getCodigo() == null) {
                continue;
            }
            if (!montos.containsKey(concepto.getCodigo())) {
                continue;
            }
            celdas.add(BoletaDualFilas.celda(concepto.getLabel(), concepto.getMonto()));
        }
        return celdas;
    }

    private static String periodoMes(PeriodoCc periodo) {
        if (periodo == null || periodo.getFechaHasta() == null) {
            return "";
        }
        return BoletaDualFilas.mesLargo(periodo.getFechaHasta().getMonthValue()).toUpperCase(Locale.ROOT)
                + " " + periodo.getFechaHasta().getYear();
    }

    private static ResumenTareo resumir(List<TareoCcDia> dias) {
        ResumenTareo resumen = new ResumenTareo();
        if (dias == null || dias.isEmpty()) {
            return resumen;
        }
        resumen.conTareo = true;
        for (TareoCcDia dia : dias) {
            if (dia.getHe60() != null) {
                resumen.he60 = resumen.he60.add(dia.getHe60());
            }
            if (dia.getHe100() != null) {
                resumen.he100 = resumen.he100.add(dia.getHe100());
            }
            if (dia.getCodigo() == CodigoTareoCc.DM) {
                resumen.diasMedicos++;
            }
        }
        // Horas y días computables salen del mismo criterio que usa la liquidación:
        // LAB con horas, de lunes a sábado. El domingo se reconoce en el dominical.
        resumen.horasOrd = DiasComputablesCc.horasOrdinarias(dias);
        resumen.diasLaborados = DiasComputablesCc.diasComputables(dias);
        return resumen;
    }

    private static String plantilla() {
        try {
            return new ClassPathResource(PLANTILLA).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("No se encontró la plantilla dual de boleta", ex);
        }
    }

    private static final class ResumenTareo {
        private boolean conTareo;
        private int diasLaborados;
        private int diasMedicos;
        private BigDecimal horasOrd = BigDecimal.ZERO;
        private BigDecimal he60 = BigDecimal.ZERO;
        private BigDecimal he100 = BigDecimal.ZERO;
    }

    /**
     * Fila fija de la boleta. Si la lista de códigos está vacía, la fila existe
     * solo como etiqueta y siempre se imprime en 0.00.
     */
    private record ConceptoFijo(String label, List<CodigoConceptoCc> codigos) {

        static ConceptoFijo de(String label, CodigoConceptoCc... codigos) {
            return new ConceptoFijo(label, List.of(codigos));
        }
    }
}
