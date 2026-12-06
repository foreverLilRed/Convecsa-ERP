package com.convecsa.erp.construccion.support;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.convecsa.erp.construccion.domain.CategoriaObrera;
import com.convecsa.erp.construccion.domain.CodigoConceptoCc;
import com.convecsa.erp.construccion.domain.CodigoTareoCc;
import com.convecsa.erp.construccion.entity.BoletaCc;
import com.convecsa.erp.construccion.entity.BoletaCcConcepto;
import com.convecsa.erp.construccion.entity.ContratoCc;
import com.convecsa.erp.construccion.entity.PeriodoCc;
import com.convecsa.erp.construccion.entity.Proyecto;
import com.convecsa.erp.construccion.entity.TareoCcDia;
import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.nomina.domain.CategoriaConcepto;
import com.convecsa.erp.nomina.domain.OrigenConcepto;
import com.convecsa.erp.persona.entity.Persona;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BoletaCcPlantillaServiceTest {

    @Test
    void incluyeLayoutDualYHe60SiHayTareo() {
        BoletaCc boleta = boletaBase();
        agregar(boleta, CategoriaConcepto.HABER, CodigoConceptoCc.JORNAL_BASICO, "Jornal básico", "89.30");

        TareoCcDia dia = new TareoCcDia();
        dia.setFecha(LocalDate.of(2026, 4, 6));
        dia.setCodigo(CodigoTareoCc.LAB);
        dia.setHorasOrd(new BigDecimal("8.50"));
        dia.setHe60(new BigDecimal("2.00"));
        dia.setHe100(BigDecimal.ZERO);

        String html = new BoletaCcPlantillaService().render(
                boleta,
                null,
                List.of(dia),
                new BigDecimal("89.30"),
                new BigDecimal("11.16"));

        assertTrue(html.contains("Copia Empleador"));
        assertTrue(html.contains("Copia Trabajador"));
        assertTrue(html.contains("NETO A PAGAR"));
        assertTrue(html.contains("Básico:"));
        assertTrue(html.contains("89.30"));
        assertTrue(html.contains("H. Extra 60%:"));
        assertTrue(html.contains(">2<") || html.contains(">2</td>"));
        assertTrue(html.contains("Operario"));
        assertTrue(html.contains("Remuneración básica"));
        assertFalse(html.contains("<th>Fecha</th>"));
        assertFalse(html.contains(">LAB<"));
        assertFalse(html.contains("{{filas_conceptos}}"));
        assertFalse(html.contains("SENATI"));
    }

    @Test
    void imprimeLosConceptosFijosEnCeroSinTareo() {
        BoletaCc boleta = boletaBase();
        String html = new BoletaCcPlantillaService().render(
                boleta,
                null,
                List.of(),
                new BigDecimal("89.30"),
                new BigDecimal("11.16"));

        assertTrue(html.contains("Copia Empleador"));
        assertTrue(html.contains("Remuneración básica"));
        assertTrue(html.contains("Asignación escolar"));
        assertTrue(html.contains("Indemnización CTS"));
        assertTrue(html.contains("Bono productividad"));
        assertTrue(html.contains("AFP aporte obligatorio"));
        assertTrue(html.contains("EsSalud 9%"));
        assertTrue(html.contains("Seguro vida ley"));
        assertTrue(html.contains("0.00"));
        assertTrue(html.contains("Fec. Inicio Vac:"));
        assertTrue(html.contains("Obra:"));
    }

    @Test
    void conservaReintegrosYDescuentosManuales() {
        BoletaCc boleta = boletaBase();
        agregar(boleta, CategoriaConcepto.HABER, CodigoConceptoCc.REINTEGRO, "Reintegro jornada", "25.00");
        agregar(boleta, CategoriaConcepto.DESCUENTO, CodigoConceptoCc.DESCUENTO_MANUAL, "Adelanto quincena", "50.00");

        String html = new BoletaCcPlantillaService().render(
                boleta, null, List.of(), BigDecimal.ZERO, BigDecimal.ZERO);

        assertTrue(html.contains("Reintegro jornada"));
        assertTrue(html.contains("25.00"));
        assertTrue(html.contains("Adelanto quincena"));
        assertTrue(html.contains("50.00"));
    }

    @Test
    void sumaConceptosDelMismoGrupoEnUnaFilaFija() {
        BoletaCc boleta = boletaBase();
        agregar(boleta, CategoriaConcepto.HABER, CodigoConceptoCc.JORNAL_BASICO, "Jornal básico", "100.00");
        agregar(boleta, CategoriaConcepto.HABER, CodigoConceptoCc.JORNAL_BASICO, "Jornal básico", "50.00");

        String html = new BoletaCcPlantillaService().render(
                boleta, null, List.of(), BigDecimal.ZERO, BigDecimal.ZERO);

        assertTrue(html.contains("150.00"));
    }

    @Test
    void diasComputableDeLaBoletaCoincideConLaLiquidacionEnPeriodoMensual() {
        BoletaCc boleta = boletaBase();
        List<TareoCcDia> dias = new ArrayList<>();
        LocalDate cursor = LocalDate.of(2026, 4, 1);
        LocalDate fin = LocalDate.of(2026, 4, 30);
        while (!cursor.isAfter(fin)) {
            TareoCcDia dia = new TareoCcDia();
            dia.setFecha(cursor);
            if (cursor.getDayOfWeek() == java.time.DayOfWeek.SUNDAY) {
                dia.setCodigo(CodigoTareoCc.LAB);
                dia.setHorasOrd(new BigDecimal("8"));
            } else if (cursor.equals(LocalDate.of(2026, 4, 6))) {
                dia.setCodigo(CodigoTareoCc.F);
                dia.setHorasOrd(BigDecimal.ZERO);
            } else {
                dia.setCodigo(CodigoTareoCc.LAB);
                dia.setHorasOrd(new BigDecimal("8.5"));
            }
            dias.add(dia);
            cursor = cursor.plusDays(1);
        }

        String html = new BoletaCcPlantillaService().render(
                boleta, null, dias, new BigDecimal("89.30"), new BigDecimal("11.16"));

        // Abril 2026: 26 dias habiles, menos la falta => 25 computables.
        // El domingo trabajado suma horas de dominical, no dias computables ni horas ordinarias.
        assertTrue(html.contains("Días computable:</td><td class=\"val\">25</td>"));
        assertTrue(html.contains("Hor. Ord.:</td><td class=\"val\">212.5</td>"));
        assertTrue(html.contains("Días D Medico:") == false);
    }

    private static BoletaCc boletaBase() {
        Proyecto proyecto = new Proyecto();
        proyecto.setCodigo("2003");
        proyecto.setNombre("OBRA DEMO");
        PeriodoCc periodo = new PeriodoCc();
        periodo.setProyecto(proyecto);
        periodo.setFechaDesde(LocalDate.of(2026, 4, 6));
        periodo.setFechaHasta(LocalDate.of(2026, 4, 12));
        Persona persona = new Persona();
        persona.setNombres("JUAN");
        persona.setApellidos("PEREZ");
        persona.setNumeroDocumento("71118318");
        persona.setPension("AFP Integra");
        Contrato contrato = new Contrato();
        contrato.setFechaInicio(LocalDate.of(2025, 1, 10));
        contrato.setActivo(true);
        ContratoCc contratoCc = new ContratoCc();
        contratoCc.setCategoria(CategoriaObrera.OPERARIO);
        contratoCc.setProyecto(proyecto);
        contrato.setConstruccionCivil(contratoCc);
        BoletaCc boleta = new BoletaCc();
        boleta.setPeriodo(periodo);
        boleta.setPersona(persona);
        boleta.setContrato(contrato);
        boleta.setTotalHaberes(new BigDecimal("100.00"));
        boleta.setTotalDescuentos(BigDecimal.ZERO);
        boleta.setNeto(new BigDecimal("100.00"));
        return boleta;
    }

    private static void agregar(
            BoletaCc boleta,
            CategoriaConcepto categoria,
            CodigoConceptoCc codigo,
            String label,
            String monto) {
        BoletaCcConcepto concepto = new BoletaCcConcepto();
        concepto.setCategoria(categoria);
        concepto.setCodigo(codigo);
        concepto.setLabel(label);
        concepto.setMonto(new BigDecimal(monto));
        concepto.setOrden(boleta.getConceptos().size());
        concepto.setOrigen(OrigenConcepto.CALCULADO);
        boleta.getConceptos().add(concepto);
    }
}
