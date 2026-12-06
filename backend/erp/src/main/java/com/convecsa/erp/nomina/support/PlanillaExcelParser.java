package com.convecsa.erp.nomina.support;

import com.convecsa.erp.nomina.domain.CategoriaConcepto;
import com.convecsa.erp.nomina.dto.BoletaConceptoExtraRequest;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
public class PlanillaExcelParser {

    public static final long TAMANO_MAXIMO = 5L * 1024 * 1024;

    public List<PlanillaExcelFila> parse(byte[] contenido, String nombreOriginal) {
        if (contenido == null || contenido.length == 0) {
            throw new IllegalArgumentException("Adjunte un archivo Excel de planilla");
        }
        if (contenido.length > TAMANO_MAXIMO) {
            throw new IllegalArgumentException("El archivo no puede superar 5 MB");
        }
        String nombre = nombreOriginal == null ? "" : nombreOriginal.trim().toLowerCase(Locale.ROOT);
        if (!nombre.endsWith(".xlsx")) {
            throw new IllegalArgumentException("El archivo debe ser .xlsx");
        }
        try (Workbook libro = new XSSFWorkbook(new ByteArrayInputStream(contenido))) {
            Sheet hoja = libro.getSheet(PlanillaExcelExporter.HOJA_PLANILLA);
            if (hoja == null) {
                hoja = libro.getNumberOfSheets() > 0 ? libro.getSheetAt(0) : null;
            }
            if (hoja == null) {
                throw new IllegalArgumentException("Falta la hoja Planilla");
            }
            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = libro.getCreationHelper().createFormulaEvaluator();
            Map<String, Integer> columnas = encabezados(hoja, formatter, evaluator);
            exigir(columnas, "dni");
            List<PlanillaExcelFila> filas = new ArrayList<>();
            for (int i = 1; i <= hoja.getLastRowNum(); i++) {
                Row row = hoja.getRow(i);
                if (row == null) {
                    continue;
                }
                String dni = texto(row, columnas.get("dni"), formatter, evaluator);
                if (dni.isBlank()) {
                    continue;
                }
                PlanillaExcelFila fila = new PlanillaExcelFila();
                fila.setFilaExcel(i + 1);
                fila.setDni(dni);
                try {
                    fila.setDiasTrabajados(entero(texto(row, columnas.get("dias_trabajados"), formatter, evaluator)));
                    fila.setAplicaAsigFamiliar(booleano(texto(row, columnas.get("asignacion_familiar"), formatter, evaluator)));
                    fila.setAfp(texto(row, columnas.get("afp"), formatter, evaluator));
                    fila.setRegimenPrevisional(regimen(texto(row, columnas.get("regimen_previsional"), formatter, evaluator)));
                    fila.setCuspp(cuspp(texto(row, columnas.get("cuspp"), formatter, evaluator)));
                    fila.setTipoComisionAfp(tipoComision(texto(row, columnas.get("tipo_comision_afp"), formatter, evaluator)));
                    for (int extra = 1; extra <= PlanillaExcelExporter.EXTRAS; extra++) {
                        String label = texto(row, columnas.get("concepto_" + extra), formatter, evaluator);
                        String montoTexto = texto(row, columnas.get("monto_" + extra), formatter, evaluator);
                        if (label.isBlank() && montoTexto.isBlank()) {
                            continue;
                        }
                        String etiqueta = etiquetaDe(label);
                        if (etiqueta.isBlank()) {
                            throw new IllegalArgumentException("Concepto extra sin nombre");
                        }
                        BoletaConceptoExtraRequest request = new BoletaConceptoExtraRequest();
                        request.setCategoria(categoriaDe(label));
                        request.setLabel(etiqueta);
                        request.setMonto(decimal(montoTexto));
                        fila.getExtras().add(request);
                    }
                } catch (IllegalArgumentException exception) {
                    fila.setError(exception.getMessage());
                }
                filas.add(fila);
            }
            if (filas.isEmpty()) {
                throw new IllegalArgumentException("El archivo no tiene filas de planilla");
            }
            return filas;
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new IllegalArgumentException("No se pudo leer el archivo Excel");
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("No se pudo leer el archivo Excel");
        }
    }

    private static Map<String, Integer> encabezados(Sheet hoja, DataFormatter formatter, FormulaEvaluator evaluator) {
        Row fila = hoja.getRow(0);
        if (fila == null) {
            throw new IllegalArgumentException("Falta la fila de encabezados");
        }
        Map<String, Integer> columnas = new LinkedHashMap<>();
        for (int i = 0; i < fila.getLastCellNum(); i++) {
            String nombre = texto(fila, i, formatter, evaluator).toLowerCase(Locale.ROOT).trim();
            if (!nombre.isBlank()) {
                columnas.put(nombre, i);
            }
        }
        return columnas;
    }

    private static void exigir(Map<String, Integer> columnas, String clave) {
        if (!columnas.containsKey(clave)) {
            throw new IllegalArgumentException("Falta la columna " + clave);
        }
    }

    private static String texto(Row fila, Integer columna, DataFormatter formatter, FormulaEvaluator evaluator) {
        if (columna == null || fila == null) {
            return "";
        }
        Cell cell = fila.getCell(columna);
        if (cell == null) {
            return "";
        }
        return formatter.formatCellValue(cell, evaluator).trim();
    }

    private static Integer entero(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(valor.replace(",", ".")).intValue();
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Días trabajados inválidos: " + valor);
        }
    }

    private static BigDecimal decimal(String valor) {
        if (valor == null || valor.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(valor.replace(",", "."));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Monto inválido: " + valor);
        }
    }

    private static Boolean booleano(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String normalizado = valor.trim().toUpperCase(Locale.ROOT);
        if (normalizado.equals("SI") || normalizado.equals("SÍ") || normalizado.equals("TRUE") || normalizado.equals("1")) {
            return true;
        }
        if (normalizado.equals("NO") || normalizado.equals("FALSE") || normalizado.equals("0")) {
            return false;
        }
        throw new IllegalArgumentException("Asignación familiar inválida: " + valor);
    }

    /** Régimen previsional: ONP o AFP. Vacío deja el valor actual de la boleta. */
    private static String regimen(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String normalizado = valor.trim().toUpperCase(Locale.ROOT);
        if (normalizado.equals("ONP") || normalizado.equals("AFP")) {
            return normalizado;
        }
        throw new IllegalArgumentException("Régimen previsional inválido: " + valor);
    }

    /**
     * CUSPP: código alfanumérico de hasta 12 caracteres, como lo emite la AFP.
     * Se acepta cualquier largo porque hay códigos históricos más cortos.
     * Vacío deja el valor actual de la ficha.
     */
    private static String cuspp(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String limpio = valor.trim().replace(" ", "").toUpperCase(Locale.ROOT);
        if (!limpio.matches("[A-Z0-9]{1,12}")) {
            throw new IllegalArgumentException("CUSPP inválido: " + valor);
        }
        return limpio;
    }

    /** Tipo de comisión AFP: FLUJO, MIXTA o NO_APLICA. Vacío deja el valor actual. */
    private static String tipoComision(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String normalizado = valor.trim().toUpperCase(Locale.ROOT)
                .replace(" ", "_")
                .replace("-", "_");
        if (normalizado.equals("FLUJO") || normalizado.equals("MIXTA")
                || normalizado.equals("NO_APLICA") || normalizado.equals("NOAPLICA")) {
            return normalizado.startsWith("NO") ? "NO_APLICA" : normalizado;
        }
        throw new IllegalArgumentException("Tipo de comisión AFP inválido: " + valor);
    }

    private static CategoriaConcepto categoriaDe(String label) {
        if (label == null) {
            return CategoriaConcepto.HABER;
        }
        String upper = label.trim().toUpperCase(Locale.ROOT);
        if (upper.startsWith("DESCUENTO:")) {
            return CategoriaConcepto.DESCUENTO;
        }
        if (upper.startsWith("APORTE_EMPLEADOR:") || upper.startsWith("APORTE:")) {
            return CategoriaConcepto.APORTE_EMPLEADOR;
        }
        return CategoriaConcepto.HABER;
    }

    private static String etiquetaDe(String label) {
        if (label == null) {
            return "";
        }
        int sep = label.indexOf(':');
        if (sep > 0) {
            String prefijo = label.substring(0, sep).trim().toUpperCase(Locale.ROOT);
            if (prefijo.equals("HABER") || prefijo.equals("DESCUENTO")
                    || prefijo.equals("APORTE_EMPLEADOR") || prefijo.equals("APORTE")) {
                return label.substring(sep + 1).trim();
            }
        }
        return label.trim();
    }
}
