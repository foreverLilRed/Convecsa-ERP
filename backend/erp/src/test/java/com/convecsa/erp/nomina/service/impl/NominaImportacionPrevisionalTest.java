package com.convecsa.erp.nomina.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.nomina.catalogo.Afp;
import com.convecsa.erp.nomina.domain.TipoComisionAfp;
import com.convecsa.erp.nomina.entity.BoletaPago;
import com.convecsa.erp.nomina.support.PlanillaExcelFila;
import com.convecsa.erp.persona.entity.Persona;
import java.util.List;
import org.junit.jupiter.api.Test;

class NominaImportacionPrevisionalTest {

    private static final List<Afp> CATALOGO = List.of(afp("HABITAT", false), afp("INTEGRA", false), afp("ONP", true));

    @Test
    void regimenOnpIgnoraElCodigoDeAfpInformado() {
        BoletaPago boleta = boleta(afp("INTEGRA", false));
        PlanillaExcelFila fila = fila();
        fila.setRegimenPrevisional("ONP");
        fila.setAfp("INTEGRA");

        assertEquals("ONP", NominaServiceImpl.resolverAfp(fila, boleta, CATALOGO).getCodigo());
    }

    @Test
    void regimenOnpNoFallaConCodigoDeAfpDesconocido() {
        BoletaPago boleta = boleta(afp("INTEGRA", false));
        PlanillaExcelFila fila = fila();
        fila.setRegimenPrevisional("ONP");
        fila.setAfp("NO_EXISTE");

        assertEquals("ONP", NominaServiceImpl.resolverAfp(fila, boleta, CATALOGO).getCodigo());
    }

    @Test
    void regimenAfpConCodigoUsaEsaAfp() {
        BoletaPago boleta = boleta(afp("ONP", true));
        PlanillaExcelFila fila = fila();
        fila.setRegimenPrevisional("AFP");
        fila.setAfp("HABITAT");

        assertEquals("HABITAT", NominaServiceImpl.resolverAfp(fila, boleta, CATALOGO).getCodigo());
    }

    @Test
    void regimenAfpSinCodigoMantieneLaAfpActualSiNoEsOnp() {
        BoletaPago boleta = boleta(afp("INTEGRA", false));
        PlanillaExcelFila fila = fila();
        fila.setRegimenPrevisional("AFP");

        assertEquals("INTEGRA", NominaServiceImpl.resolverAfp(fila, boleta, CATALOGO).getCodigo());
    }

    @Test
    void regimenAfpSinCodigoFallaSiLaActualEsOnp() {
        BoletaPago boleta = boleta(afp("ONP", true));
        PlanillaExcelFila fila = fila();
        fila.setRegimenPrevisional("AFP");

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> NominaServiceImpl.resolverAfp(fila, boleta, CATALOGO));
        assertTrue(error.getMessage().contains("régimen AFP"));
    }

    @Test
    void sinRegimenMantieneElComportamientoAnterior() {
        BoletaPago boleta = boleta(afp("INTEGRA", false));
        PlanillaExcelFila fila = fila();
        fila.setAfp("HABITAT");

        assertEquals("HABITAT", NominaServiceImpl.resolverAfp(fila, boleta, CATALOGO).getCodigo());
    }

    @Test
    void actualizaCusppTipoDeComisionYPensionEnLaFicha() {
        BoletaPago boleta = boleta(afp("INTEGRA", false));
        PlanillaExcelFila fila = fila();
        fila.setRegimenPrevisional("AFP");
        fila.setCuspp("123456789012");
        fila.setTipoComisionAfp("MIXTA");

        assertTrue(NominaServiceImpl.actualizarFichaPrevisional(fila, boleta));
        assertEquals("123456789012", boleta.getPersona().getCuspp());
        assertEquals(TipoComisionAfp.MIXTA, boleta.getPersona().getTipoComisionAfp());
        assertEquals("INTEGRA", boleta.getPersona().getPension());
    }

    @Test
    void noTocaLaFichaSiLaFilaNoTraeDatosPrevisionales() {
        BoletaPago boleta = boleta(afp("INTEGRA", false));
        boleta.getPersona().setCuspp("999999999999");

        assertFalse(NominaServiceImpl.actualizarFichaPrevisional(fila(), boleta));
        assertEquals("999999999999", boleta.getPersona().getCuspp());
    }

    private static PlanillaExcelFila fila() {
        PlanillaExcelFila fila = new PlanillaExcelFila();
        fila.setDni("90000001");
        return fila;
    }

    private static BoletaPago boleta(Afp afp) {
        Persona persona = new Persona();
        persona.setNombres("ANA");
        persona.setApellidos("PEREZ");
        persona.setNumeroDocumento("90000001");
        persona.setTipoComisionAfp(TipoComisionAfp.FLUJO);
        BoletaPago boleta = new BoletaPago();
        boleta.setPersona(persona);
        boleta.setContrato(new Contrato());
        boleta.setAfp(afp);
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
