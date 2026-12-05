package com.convecsa.erp.construccion.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class HorasExtrasCcTest {

    @Test
    void repartePrimerasDosHorasAl60YElRestoAl100() {
        HorasExtrasCc he = HorasExtrasCc.repartir(new BigDecimal("3"), new BigDecimal("2"), new BigDecimal("4"));
        assertEquals(0, new BigDecimal("2.00").compareTo(he.he60()));
        assertEquals(0, new BigDecimal("1.00").compareTo(he.he100()));
        assertEquals(0, new BigDecimal("3.00").compareTo(he.total()));
    }

    @Test
    void dejaTodoAl60CuandoNoSuperaElLimite() {
        HorasExtrasCc he = HorasExtrasCc.repartir(new BigDecimal("1.5"), new BigDecimal("2"), new BigDecimal("4"));
        assertEquals(0, new BigDecimal("1.50").compareTo(he.he60()));
        assertEquals(0, BigDecimal.ZERO.compareTo(he.he100()));
    }

    @Test
    void pasaTodoAl100CuandoElLimiteEsCero() {
        HorasExtrasCc he = HorasExtrasCc.repartir(new BigDecimal("2"), BigDecimal.ZERO, new BigDecimal("4"));
        assertEquals(0, BigDecimal.ZERO.compareTo(he.he60()));
        assertEquals(0, new BigDecimal("2.00").compareTo(he.he100()));
    }

    @Test
    void aceptaJustoElTopeDelDia() {
        HorasExtrasCc he = HorasExtrasCc.repartir(new BigDecimal("4"), new BigDecimal("2"), new BigDecimal("4"));
        assertEquals(0, new BigDecimal("2.00").compareTo(he.he60()));
        assertEquals(0, new BigDecimal("2.00").compareTo(he.he100()));
    }

    @Test
    void rechazaSobreElTopeDelDia() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> HorasExtrasCc.repartir(new BigDecimal("5"), new BigDecimal("2"), new BigDecimal("4")));
        assertEquals("Las horas extras superan el tope de 4.00 h del día", error.getMessage());
    }

    @Test
    void rechazaHorasNegativas() {
        assertThrows(
                IllegalArgumentException.class,
                () -> HorasExtrasCc.repartir(new BigDecimal("-1"), new BigDecimal("2"), new BigDecimal("4")));
    }

    @Test
    void sinHorasDevuelveCeros() {
        HorasExtrasCc he = HorasExtrasCc.repartir(null, new BigDecimal("2"), new BigDecimal("4"));
        assertEquals(0, BigDecimal.ZERO.compareTo(he.he60()));
        assertEquals(0, BigDecimal.ZERO.compareTo(he.he100()));
        assertEquals(0, BigDecimal.ZERO.compareTo(HorasExtrasCc.ninguna().total()));
    }
}
