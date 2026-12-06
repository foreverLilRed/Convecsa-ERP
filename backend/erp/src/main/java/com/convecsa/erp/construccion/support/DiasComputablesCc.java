package com.convecsa.erp.construccion.support;

import com.convecsa.erp.construccion.domain.CodigoTareoCc;
import com.convecsa.erp.construccion.entity.TareoCcDia;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/**
 * Cálculo único de los días computables y horas ordinarias de construcción civil.
 *
 * <p>El régimen paga jornal por día efectivamente laborado. El domingo no entra en el
 * jornal básico ni en los días computables: se reconoce aparte como dominical
 * (un sexto de las horas de la semana). Por eso el domingo se excluye siempre,
 * sin importar si el periodo es semanal, quincenal o mensual.
 *
 * <p>Antes de este helper la boleta y la liquidación contaban distinto: la boleta
 * sumaba todos los días con código LAB (aunque no tuvieran horas y aunque fueran
 * domingo) y todas las horas, mientras la liquidación solo contaba LAB con horas y
 * excluía el domingo. La diferencia crecía con el largo del periodo, así que en un
 * periodo semanal casi no se notaba y en uno mensual descuadraba grati, escolaridad
 * y el "Días computable" impreso.
 */
public final class DiasComputablesCc {

    private DiasComputablesCc() {
    }

    /**
     * Horas ordinarias que forman el jornal básico: días LAB de lunes a sábado.
     * El domingo queda fuera porque se reconoce en el dominical.
     */
    public static BigDecimal horasOrdinarias(List<TareoCcDia> dias) {
        BigDecimal total = BigDecimal.ZERO;
        for (TareoCcDia dia : dias) {
            if (!esDiaOrdinario(dia)) {
                continue;
            }
            total = total.add(horas(dia));
        }
        return total;
    }

    /**
     * Días computables: días LAB con horas mayores que cero fuera del domingo.
     * Son los que forman jornal básico y sirven de base para gratificación y escolaridad.
     */
    public static int diasComputables(List<TareoCcDia> dias) {
        int total = 0;
        for (TareoCcDia dia : dias) {
            if (!esDiaOrdinario(dia) || horas(dia).signum() <= 0) {
                continue;
            }
            total++;
        }
        return Math.min(total, diasLaborables(dias));
    }

    /**
     * Días de lunes a sábado que cubre el rango de fechas del periodo.
     * Sirve de tope: un periodo semanal admite como máximo 6 días computables,
     * uno mensual los días hábiles de ese mes (menos los domingos).
     */
    public static int diasLaborables(List<TareoCcDia> dias) {
        int total = 0;
        for (TareoCcDia dia : dias) {
            if (dia.getFecha() != null && dia.getFecha().getDayOfWeek() != DayOfWeek.SUNDAY) {
                total++;
            }
        }
        return total;
    }

    /** Días de lunes a sábado entre dos fechas, ambos inclusive. */
    public static int diasLaborables(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) {
            return 0;
        }
        int total = 0;
        LocalDate cursor = desde;
        while (!cursor.isAfter(hasta)) {
            if (cursor.getDayOfWeek() != DayOfWeek.SUNDAY) {
                total++;
            }
            cursor = cursor.plusDays(1);
        }
        return total;
    }

    private static boolean esDiaOrdinario(TareoCcDia dia) {
        if (dia == null || dia.getFecha() == null) {
            return false;
        }
        if (dia.getFecha().getDayOfWeek() == DayOfWeek.SUNDAY) {
            return false;
        }
        return dia.getCodigo() == null || dia.getCodigo() == CodigoTareoCc.LAB;
    }

    private static BigDecimal horas(TareoCcDia dia) {
        return dia.getHorasOrd() == null ? BigDecimal.ZERO : dia.getHorasOrd();
    }
}
