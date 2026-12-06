package com.convecsa.erp.construccion.dto;

import com.convecsa.erp.construccion.domain.CategoriaObrera;
import java.time.LocalDate;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DestacamentoCcDTO {

    private final Long id;
    private final Long contratoId;
    private final Long personaId;
    private final String personaNombres;
    private final String personaApellidos;
    private final String numeroDocumento;
    private final Long proyectoId;
    private final String proyectoCodigo;
    private final String proyectoNombre;
    private final Long proyectoOrigenId;
    private final String proyectoOrigenNombre;
    private final LocalDate fechaDesde;
    private final LocalDate fechaHasta;
    private final String motivo;
    private final String centroCosto;
    private final CategoriaObrera categoriaObrera;
    private final Long plantillaId;
    private final String plantillaCodigo;
    private final LocalDate fechaEmision;
    private final String ciudadEmision;
    private final String estado;
}
