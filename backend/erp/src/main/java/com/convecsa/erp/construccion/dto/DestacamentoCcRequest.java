package com.convecsa.erp.construccion.dto;

import com.convecsa.erp.construccion.domain.CategoriaObrera;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DestacamentoCcRequest {

    @NotNull
    private Long contratoId;

    @NotNull
    private Long proyectoId;

    @NotNull
    private LocalDate fechaDesde;

    @NotNull
    private LocalDate fechaHasta;

    @NotBlank
    @Size(max = 500)
    private String motivo;

    @Size(max = 40)
    private String centroCosto;

    private CategoriaObrera categoriaObrera;

    private Long plantillaId;

    @Size(max = 80)
    private String ciudadEmision;
}
