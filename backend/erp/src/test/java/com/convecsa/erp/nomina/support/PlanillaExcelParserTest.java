package com.convecsa.erp.nomina.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.convecsa.erp.nomina.domain.CategoriaConcepto;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class PlanillaExcelParserTest {

    private final PlanillaExcelParser parser = new PlanillaExcelParser();

    @Test
    void leeFilasYConceptosExtra() throws Exception {
        byte[] archivo = libro((libro) -> {
            Sheet hoja = libro.createSheet("Planilla");
            Row encabezado = hoja.createRow(0);
            String[] columnas = PlanillaExcelExporter.encabezadosPlanilla();
            for (int i = 0; i < columnas.length; i++) {
                encabezado.createCell(i).setCellValue(columnas[i]);
            }
            Row fila = hoja.createRow(1);
            fila.createCell(0).setCellValue("90000001");
            fila.createCell(1).setCellValue("Pérez Ana");
            fila.createCell(2).setCellValue("Operario");
            fila.createCell(3).setCellValue(28);
            fila.createCell(4).setCellValue("SI");
            fila.createCell(5).setCellValue("ONP");
            fila.createCell(6).setCellValue("DESCUENTO:Adelanto");
            fila.createCell(7).setCellValue(150);
        });

        List<PlanillaExcelFila> filas = parser.parse(archivo, "planilla.xlsx");
        assertEquals(1, filas.size());
        PlanillaExcelFila fila = filas.get(0);
        assertEquals("90000001", fila.getDni());
        assertEquals(28, fila.getDiasTrabajados());
        assertEquals(Boolean.TRUE, fila.getAplicaAsigFamiliar());
        assertEquals("ONP", fila.getAfp());
        assertEquals(1, fila.getExtras().size());
        assertEquals(CategoriaConcepto.DESCUENTO, fila.getExtras().get(0).getCategoria());
        assertEquals("Adelanto", fila.getExtras().get(0).getLabel());
        assertEquals(0, new BigDecimal("150").compareTo(fila.getExtras().get(0).getMonto()));
    }

    @Test
    void marcaErrorDeFilaSinAbortarElArchivo() throws Exception {
        byte[] archivo = libro((libro) -> {
            Sheet hoja = libro.createSheet("Planilla");
            Row encabezado = hoja.createRow(0);
            encabezado.createCell(0).setCellValue("dni");
            encabezado.createCell(1).setCellValue("dias_trabajados");
            encabezado.createCell(2).setCellValue("asignacion_familiar");
            Row mala = hoja.createRow(1);
            mala.createCell(0).setCellValue("90000001");
            mala.createCell(2).setCellValue("TALVEZ");
            Row buena = hoja.createRow(2);
            buena.createCell(0).setCellValue("90000002");
            buena.createCell(1).setCellValue(30);
            buena.createCell(2).setCellValue("NO");
        });

        List<PlanillaExcelFila> filas = parser.parse(archivo, "planilla.xlsx");
        assertEquals(2, filas.size());
        assertTrue(filas.get(0).getError() != null && filas.get(0).getError().contains("Asignación familiar"));
        assertEquals(Integer.valueOf(30), filas.get(1).getDiasTrabajados());
        assertEquals(Boolean.FALSE, filas.get(1).getAplicaAsigFamiliar());
    }

    @Test
    void rechazaExtensionDistintaDeXlsx() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> parser.parse(new byte[] {1, 2, 3}, "planilla.xls"));
        assertEquals("El archivo debe ser .xlsx", error.getMessage());
    }

    private static byte[] libro(LibroWriter writer) throws Exception {
        try (XSSFWorkbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            writer.write(libro);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    @FunctionalInterface
    private interface LibroWriter {
        void write(XSSFWorkbook libro) throws Exception;
    }
}
