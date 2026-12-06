package com.convecsa.erp.nomina.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PlanillaImportResumenDTO {
    private final int aplicadas;
    private final int errores;
    private final int fichasActualizadas;
    private final List<String> detalles;
}
