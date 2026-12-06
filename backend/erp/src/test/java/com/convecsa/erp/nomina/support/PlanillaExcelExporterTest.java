package com.convecsa.erp.nomina.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.nomina.catalogo.Afp;
import com.convecsa.erp.nomina.domain.TipoComisionAfp;
import com.convecsa.erp.nomina.entity.BoletaPago;
import com.convecsa.erp.nomina.entity.PeriodoNomina;
import com.convecsa.erp.persona.entity.Persona;
import java.util.List;
import org.junit.jupiter.api.Test;

/** La plantilla exportada debe poder reimportarse sin perder los datos previsionales. */
class PlanillaExcelExporterTest {

    private final PlanillaExcelExporter exportador = new PlanillaExcelExporter();
    private final PlanillaExcelParser parser = new PlanillaExcelParser();

    @Test
    void exportaEImportaLosDatosPrevisionales() {
        PeriodoNomina periodo = new PeriodoNomina();
        periodo.setAnio(2026);
        periodo.setMes(10);
        byte[] excel = exportador.exportar(periodo, List.of(boletaAfp()));
        List<PlanillaExcelFila> filas = parser.parse(excel, "planilla.xlsx");

        assertEquals(1, filas.size());
        PlanillaExcelFila fila = filas.get(0);
        assertEquals(null, fila.getError());
        assertEquals("90000001", fila.getDni());
        assertEquals("INTEGRA", fila.getAfp());
        assertEquals("AFP", fila.getRegimenPrevisional());
        assertEquals("123456789012", fila.getCuspp());
        assertEquals("MIXTA", fila.getTipoComisionAfp());
    }

    @Test
    void enOnpDejaVacioElTipoDeComision() {
        PeriodoNomina periodo = new PeriodoNomina();
        periodo.setAnio(2026);
        periodo.setMes(10);
        byte[] excel = exportador.exportar(periodo, List.of(boletaOnp()));
        PlanillaExcelFila fila = parser.parse(excel, "planilla.xlsx").get(0);

        assertEquals("ONP", fila.getRegimenPrevisional());
        assertEquals(null, fila.getTipoComisionAfp());
        assertTrue(fila.getAfp().equals("ONP"));
    }

    private static BoletaPago boletaAfp() {
        return boleta(afp("INTEGRA", false), TipoComisionAfp.MIXTA, "123456789012");
    }

    private static BoletaPago boletaOnp() {
        return boleta(afp("ONP", true), TipoComisionAfp.FLUJO, null);
    }

    private static BoletaPago boleta(Afp afp, TipoComisionAfp tipo, String cuspp) {
        Persona persona = new Persona();
        persona.setNombres("ANA");
        persona.setApellidos("PEREZ");
        persona.setNumeroDocumento("90000001");
        persona.setTipoComisionAfp(tipo);
        persona.setCuspp(cuspp);
        BoletaPago boleta = new BoletaPago();
        boleta.setPersona(persona);
        boleta.setContrato(new Contrato());
        boleta.setAfp(afp);
        boleta.setDiasTrabajados(30);
        return boleta;
    }

    private static Afp afp(String codigo, boolean onp) {
        Afp afp = new Afp();
        afp.setCodigo(codigo);
        afp.setLabel("AFP " + codigo);
        afp.setEsOnp(onp);
        afp.setActivo(true);
        return afp;
    }
}
