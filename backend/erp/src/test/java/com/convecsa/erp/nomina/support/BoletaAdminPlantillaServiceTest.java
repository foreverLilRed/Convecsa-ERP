package com.convecsa.erp.nomina.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.convecsa.erp.contrato.catalogo.CategoriaContrato;
import com.convecsa.erp.contrato.catalogo.RegimenLaboral;
import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.nomina.catalogo.Afp;
import com.convecsa.erp.nomina.domain.CategoriaConcepto;
import com.convecsa.erp.nomina.domain.CodigoConcepto;
import com.convecsa.erp.nomina.domain.OrigenConcepto;
import com.convecsa.erp.nomina.entity.BoletaConcepto;
import com.convecsa.erp.nomina.entity.BoletaPago;
import com.convecsa.erp.nomina.entity.PeriodoNomina;
import com.convecsa.erp.persona.entity.Persona;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BoletaAdminPlantillaServiceTest {

    private final BoletaAdminPlantillaService servicio = new BoletaAdminPlantillaService();

    @Test
    void imprimeLayoutDualConLosConceptosFijosYNeto() {
        BoletaPago boleta = boletaBase();
        agregar(boleta, CategoriaConcepto.HABER, CodigoConcepto.SUELDO_BASICO, "Sueldo básico", "2500.00");
        agregar(boleta, CategoriaConcepto.HABER, CodigoConcepto.ASIG_FAMILIAR, "Asignación familiar", "113.00");
        agregar(boleta, CategoriaConcepto.DESCUENTO, CodigoConcepto.APORTE_ONP, "Aporte ONP", "339.69");
        agregar(boleta, CategoriaConcepto.APORTE_EMPLEADOR, CodigoConcepto.ESSALUD, "EsSalud", "235.17");
        boleta.setTotalHaberes(new BigDecimal("2613.00"));
        boleta.setTotalDescuentos(new BigDecimal("339.69"));
        boleta.setTotalAportesEmpleador(new BigDecimal("235.17"));
        boleta.setNeto(new BigDecimal("2273.31"));

        String html = servicio.render(boleta, null);

        assertTrue(html.contains("Copia Empleador"));
        assertTrue(html.contains("Copia Trabajador"));
        assertTrue(html.contains("BOLETA DE PAGO"));
        assertTrue(html.contains("DATOS DEL TRABAJADOR"));
        assertTrue(html.contains("NETO A PAGAR"));
        assertTrue(html.contains("Remuneración básica"));
        assertTrue(html.contains("Asignación familiar"));
        assertTrue(html.contains("ONP"));
        assertTrue(html.contains("SENATI"));
        assertTrue(html.contains("2,613.00"));
        assertTrue(html.contains("2,273.31"));
        assertFalse(html.contains("{{filas_conceptos}}"));
        assertFalse(html.contains("{{neto}}"));
        assertFalse(html.contains("{{ficha_col1}}"));
    }

    @Test
    void imprimeCerosCuandoNoHayMonto() {
        BoletaPago boleta = boletaBase();

        String html = servicio.render(boleta, null);

        assertTrue(html.contains("Movilidad"));
        assertTrue(html.contains("Refrigerio"));
        assertTrue(html.contains("Vacaciones truncas"));
        assertTrue(html.contains("CTS del periodo"));
        assertTrue(html.contains("Tardanzas"));
        assertTrue(html.contains("Préstamo"));
        assertTrue(html.contains("Faltas"));
        assertTrue(html.contains("Otros descuentos"));
        assertTrue(html.contains("Seguro vida ley"));
        assertTrue(html.contains("0.00"));
    }

    @Test
    void conservaConceptosExtraDelTareoYManuales() {
        BoletaPago boleta = boletaBase();
        agregar(boleta, CategoriaConcepto.HABER, CodigoConcepto.EXTRA, "Trabajo nocturno", "20.00");
        agregar(boleta, CategoriaConcepto.DESCUENTO, CodigoConcepto.EXTRA, "Adelanto quincena", "150.00");

        String html = servicio.render(boleta, null);

        assertTrue(html.contains("Trabajo nocturno"));
        assertTrue(html.contains("20.00"));
        assertTrue(html.contains("Adelanto quincena"));
        assertTrue(html.contains("150.00"));
    }

    @Test
    void fichaUsaDatosDelContratoYDiasNoEfectivos() {
        BoletaPago boleta = boletaBase();
        boleta.setDiasTrabajados(26);

        Map<String, String> tokens = servicio.tokens(boleta, null);

        assertTrue(tokens.get("ficha_col3").contains("2,500.00"));
        assertTrue(tokens.get("ficha_col3").contains("Días No Efect."));
        assertTrue(tokens.get("ficha_col3").contains("4"));
        assertTrue(tokens.get("ficha_col2").contains("Régimen General"));
        assertTrue(tokens.get("ficha_col2").contains("ADMINISTRADOR"));
        assertTrue(tokens.get("ficha_col1").contains("ONP"));
        assertEquals("SETIEMBRE 2026", tokens.get("periodo_mes"));
        assertEquals("CONVECSA", tokens.get("logo_marca_texto"));
        assertEquals("01/09/2026 AL 30/09/2026", tokens.get("periodo_titulo"));
    }

    private static BoletaPago boletaBase() {
        Persona persona = new Persona();
        persona.setNombres("PEDRO");
        persona.setApellidos("ROJAS");
        persona.setNumeroDocumento("8644232");
        Contrato contrato = new Contrato();
        contrato.getMetadata().put("cargo", "ADMINISTRADOR");
        contrato.setFechaInicio(LocalDate.of(2024, 3, 1));
        contrato.setSueldo(new BigDecimal("2500.00"));
        contrato.setActivo(true);
        RegimenLaboral regimen = new RegimenLaboral();
        regimen.setCodigo("REGIMEN_GENERAL");
        regimen.setLabel("Régimen General");
        CategoriaContrato categoria = new CategoriaContrato();
        categoria.setRegimenLaboral(regimen);
        contrato.setCategoriaContrato(categoria);
        PeriodoNomina periodo = new PeriodoNomina();
        periodo.setAnio(2026);
        periodo.setMes(9);
        Afp afp = new Afp();
        afp.setLabel("ONP");
        afp.setEsOnp(true);
        BoletaPago boleta = new BoletaPago();
        boleta.setPersona(persona);
        boleta.setContrato(contrato);
        boleta.setPeriodo(periodo);
        boleta.setAfp(afp);
        boleta.setDiasTrabajados(30);
        return boleta;
    }

    private static void agregar(
            BoletaPago boleta, CategoriaConcepto categoria, CodigoConcepto codigo, String label, String monto) {
        BoletaConcepto concepto = new BoletaConcepto();
        concepto.setCategoria(categoria);
        concepto.setCodigo(codigo);
        concepto.setLabel(label);
        concepto.setMonto(new BigDecimal(monto));
        concepto.setOrden(boleta.getConceptos().size() + 1);
        concepto.setOrigen(OrigenConcepto.CALCULADO);
        boleta.addConcepto(concepto);
    }
}
