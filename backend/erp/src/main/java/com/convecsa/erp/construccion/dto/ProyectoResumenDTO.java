package com.convecsa.erp.construccion.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Builder;
import lombok.Getter;

/**
 * Indicadores de una obra para la grilla de cards. Se calcula en lote para no
 * disparar una consulta por tarjeta.
 */
@Getter
@Builder
public class ProyectoResumenDTO {

    private final Long proyectoId;
    private final int obrerosActivos;
    private final int alertas;
    private final int alertasCriticas;
    /** Porcentaje de avance del mes en curso sobre el presupuesto vigente; null si no hay avance. */
    private final BigDecimal avanceMesPct;
    private final int valorizacionesPendientes;
    private final int periodosBorrador;
    private final LocalDate ultimoTareo;
}
