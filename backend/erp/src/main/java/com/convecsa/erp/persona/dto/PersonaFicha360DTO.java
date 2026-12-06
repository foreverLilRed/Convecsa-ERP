package com.convecsa.erp.persona.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/**
 * Ficha consolidada de una persona: datos de la ficha, contratos, asistencias del mes,
 * últimas boletas, vacaciones y cumplimiento documental.
 */
@Getter
@Builder
public class PersonaFicha360DTO {

    private final PersonaDTO persona;

    /** Tipo de comisión AFP de la ficha; no viene en PersonaDTO. */
    private final String tipoComisionAfp;

    private final List<ContratoResumen> contratos;

    private final AsistenciaMes asistenciaMes;

    private final List<BoletaResumen> boletas;

    private final VacacionesResumen vacaciones;

    private final DocumentosResumen documentos;

    @Getter
    @Builder
    public static class ContratoResumen {
        private final Long id;
        private final String titulo;
        private final String regimen;
        private final String tipoContrato;
        private final LocalDate fechaInicio;
        private final LocalDate fechaFin;
        private final BigDecimal sueldo;
        private final boolean activo;
        /** Obra asignada cuando el contrato es de construcción civil. */
        private final String obra;
        private final String categoriaObrera;
    }

    @Getter
    @Builder
    public static class AsistenciaMes {
        private final int anio;
        private final int mes;
        private final int diasComputables;
        private final int faltas;
        private final int tardanzas;
        private final int diasDescansoMedico;
    }

    @Getter
    @Builder
    public static class BoletaResumen {
        private final Long id;
        private final int anio;
        private final int mes;
        private final BigDecimal totalHaberes;
        private final BigDecimal totalDescuentos;
        private final BigDecimal neto;
        private final String afp;
    }

    @Getter
    @Builder
    public static class VacacionesResumen {
        private final int diasSolicitados;
        private final int diasAprobados;
        private final List<VacacionItem> solicitudes;
    }

    @Getter
    @Builder
    public static class VacacionItem {
        private final Long id;
        private final String tipo;
        private final String estado;
        private final LocalDate periodoInicio;
        private final LocalDate periodoFin;
        private final int diasSolicitados;
        private final LocalDate fechaInicio;
        private final LocalDate fechaFin;
    }

    @Getter
    @Builder
    public static class DocumentosResumen {
        private final LocalDate fechaVigenciaEmo;
        private final String aptitudMedica;
        private final boolean emoVencido;
        private final int documentosConformes;
        private final int documentosTotal;
        private final int cuentasBancarias;
        private final int experienciasLaborales;
    }
}
