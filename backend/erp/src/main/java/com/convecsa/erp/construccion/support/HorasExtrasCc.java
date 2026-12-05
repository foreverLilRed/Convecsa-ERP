package com.convecsa.erp.construccion.support;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Reparto de horas extras del régimen de construcción civil.
 *
 * <p>Las primeras horas del día se pagan con sobretasa del 60 % y el excedente con
 * sobretasa del 100 %. Los límites vienen de {@code cc_parametro_anual} para poder
 * ajustarlos por año sin tocar código.
 */
public record HorasExtrasCc(BigDecimal he60, BigDecimal he100) {

    private static final RoundingMode RM = RoundingMode.HALF_UP;

    public static HorasExtrasCc ninguna() {
        return new HorasExtrasCc(BigDecimal.ZERO.setScale(2, RM), BigDecimal.ZERO.setScale(2, RM));
    }

    /**
     * Reparte el total de horas extras del día.
     *
     * @param total    horas extras registradas (no negativas)
     * @param limite60 horas que se pagan al 60 % antes de pasar al 100 %
     * @param topeDia  máximo de horas extras permitidas en el día
     */
    public static HorasExtrasCc repartir(BigDecimal total, BigDecimal limite60, BigDecimal topeDia) {
        BigDecimal horas = total == null ? BigDecimal.ZERO : total;
        if (horas.signum() < 0) {
            throw new IllegalArgumentException("Las horas extras no pueden ser negativas");
        }
        BigDecimal limite = limite60 == null ? new BigDecimal("2.00") : limite60;
        BigDecimal tope = topeDia == null ? new BigDecimal("4.00") : topeDia;
        if (limite.signum() < 0) {
            limite = BigDecimal.ZERO;
        }
        if (tope.signum() < 0) {
            tope = BigDecimal.ZERO;
        }
        if (horas.compareTo(tope) > 0) {
            throw new IllegalArgumentException(
                    "Las horas extras superan el tope de " + tope.setScale(2, RM) + " h del día");
        }
        BigDecimal he60 = horas.min(limite).setScale(2, RM);
        BigDecimal he100 = horas.subtract(he60).setScale(2, RM);
        if (he100.signum() < 0) {
            he100 = BigDecimal.ZERO.setScale(2, RM);
        }
        return new HorasExtrasCc(he60, he100);
    }

    public BigDecimal total() {
        return he60.add(he100).setScale(2, RM);
    }
}
