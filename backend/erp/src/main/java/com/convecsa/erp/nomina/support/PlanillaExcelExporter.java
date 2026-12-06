package com.convecsa.erp.nomina.support;

import com.convecsa.erp.nomina.domain.OrigenConcepto;
import com.convecsa.erp.nomina.entity.BoletaConcepto;
import com.convecsa.erp.nomina.entity.BoletaPago;
import com.convecsa.erp.nomina.entity.PeriodoNomina;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
public class PlanillaExcelExporter {

    static final String HOJA_PLANILLA = "Planilla";
    static final String HOJA_TOTALES = "Totales";
    static final int EXTRAS = 5;

    public byte[] exportar(PeriodoNomina periodo, List<BoletaPago> boletas) {
        List<BoletaPago> filas = boletas == null ? List.of() : boletas.stream()
                .sorted(Comparator
                        .comparing((BoletaPago boleta) -> nulo(boleta.getPersona().getApellidos()), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(boleta -> nulo(boleta.getPersona().getNombres()), String.CASE_INSENSITIVE_ORDER))
                .toList();
        try (XSSFWorkbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet planilla = libro.createSheet(HOJA_PLANILLA);
            escribirEncabezado(planilla, encabezadosPlanilla());
            int filaNro = 1;
            for (BoletaPago boleta : filas) {
                Row fila = planilla.createRow(filaNro++);
                texto(fila, 0, boleta.getPersona().getNumeroDocumento());
                texto(fila, 1, nulo(boleta.getPersona().getApellidos()) + " " + nulo(boleta.getPersona().getNombres()));
                texto(fila, 2, boleta.getContrato() == null ? "" : nulo(boleta.getContrato().getTitulo()));
                numero(fila, 3, BigDecimal.valueOf(boleta.getDiasTrabajados()));
                texto(fila, 4, boleta.isAplicaAsigFamiliar() ? "SI" : "NO");
                texto(fila, 5, boleta.getAfp() == null ? "" : boleta.getAfp().getCodigo());
                texto(fila, 6, regimenPrevisional(boleta));
                texto(fila, 7, nulo(boleta.getPersona().getCuspp()));
                texto(fila, 8, tipoComisionAfp(boleta));
                List<BoletaConcepto> extras = boleta.getConceptos() == null ? List.of() : boleta.getConceptos().stream()
                        .filter(concepto -> concepto.getOrigen() == OrigenConcepto.MANUAL)
                        .toList();
                for (int i = 0; i < EXTRAS; i++) {
                    if (i >= extras.size()) {
                        continue;
                    }
                    BoletaConcepto extra = extras.get(i);
                    texto(fila, 9 + i * 2, extra.getCategoria().name() + ":" + extra.getLabel());
                    numero(fila, 10 + i * 2, extra.getMonto());
                }
            }
            autoSize(planilla, encabezadosPlanilla().length);

            Sheet totales = libro.createSheet(HOJA_TOTALES);
            escribirEncabezado(totales, new String[] {"dni", "trabajador", "haberes", "descuentos", "neto"});
            int totalNro = 1;
            for (BoletaPago boleta : filas) {
                Row fila = totales.createRow(totalNro++);
                texto(fila, 0, boleta.getPersona().getNumeroDocumento());
                texto(fila, 1, nulo(boleta.getPersona().getApellidos()) + " " + nulo(boleta.getPersona().getNombres()));
                numero(fila, 2, boleta.getTotalHaberes());
                numero(fila, 3, boleta.getTotalDescuentos());
                numero(fila, 4, boleta.getNeto());
            }
            autoSize(totales, 5);
            if (periodo != null) {
                libro.getProperties().getCoreProperties()
                        .setTitle("Planilla " + periodo.getAnio() + "-" + String.format("%02d", periodo.getMes()));
            }
            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("No se pudo generar el Excel de planilla", exception);
        }
    }

    static String[] encabezadosPlanilla() {
        return new String[] {
            "dni", "trabajador", "cargo", "dias_trabajados", "asignacion_familiar", "afp",
            "regimen_previsional", "cuspp", "tipo_comision_afp",
            "concepto_1", "monto_1", "concepto_2", "monto_2", "concepto_3", "monto_3",
            "concepto_4", "monto_4", "concepto_5", "monto_5"
        };
    }

    private static String nulo(String valor) {
        return valor == null ? "" : valor;
    }

    /** Régimen previsional legible para la plantilla: ONP o AFP. */
    private static String regimenPrevisional(BoletaPago boleta) {
        if (boleta.getAfp() == null) {
            return "";
        }
        return boleta.getAfp().isEsOnp() ? "ONP" : "AFP";
    }

    /** Tipo de comisión AFP que usa el cálculo; en ONP no aplica. */
    private static String tipoComisionAfp(BoletaPago boleta) {
        if (boleta.getAfp() == null || boleta.getAfp().isEsOnp()) {
            return "";
        }
        return boleta.getPersona().getTipoComisionAfp() == null
                ? ""
                : boleta.getPersona().getTipoComisionAfp().name();
    }

    private static void escribirEncabezado(Sheet hoja, String[] columnas) {
        Row fila = hoja.createRow(0);
        for (int i = 0; i < columnas.length; i++) {
            texto(fila, i, columnas[i]);
        }
    }

    private static void autoSize(Sheet hoja, int columnas) {
        for (int i = 0; i < columnas; i++) {
            hoja.autoSizeColumn(i);
        }
    }

    private static void texto(Row fila, int columna, String valor) {
        Cell cell = fila.createCell(columna);
        if (valor != null) {
            cell.setCellValue(valor);
        }
    }

    private static void numero(Row fila, int columna, BigDecimal valor) {
        Cell cell = fila.createCell(columna);
        if (valor != null) {
            cell.setCellValue(valor.doubleValue());
        }
    }
}
