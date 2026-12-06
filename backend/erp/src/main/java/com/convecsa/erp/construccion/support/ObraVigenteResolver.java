package com.convecsa.erp.construccion.support;

import com.convecsa.erp.construccion.domain.CategoriaObrera;
import com.convecsa.erp.construccion.entity.ContratoCc;
import com.convecsa.erp.construccion.entity.DestacamentoCc;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Resuelve en qué obra presta servicios un obrero en una fecha determinada.
 *
 * <p>El contrato conserva su obra base; un destacamento vigente la reemplaza
 * solo mientras cubre la fecha consultada.
 */
public final class ObraVigenteResolver {

    private ObraVigenteResolver() {}

    /** Destacamento que cubre la fecha, si existe. */
    public static Optional<DestacamentoCc> destacamentoEn(List<DestacamentoCc> destacamentos, LocalDate fecha) {
        if (destacamentos == null || destacamentos.isEmpty() || fecha == null) {
            return Optional.empty();
        }
        return destacamentos.stream()
                .filter(destacamento -> !fecha.isBefore(destacamento.getFechaDesde())
                        && !fecha.isAfter(destacamento.getFechaHasta()))
                .findFirst();
    }

    /**
     * Categoría que corresponde al día: la del destacamento si lo define,
     * si no la del contrato base.
     */
    public static CategoriaObrera categoriaEn(
            ContratoCc contratoCc, DestacamentoCc destacamento, CategoriaObrera porDefecto) {
        if (destacamento != null && destacamento.getCategoriaObrera() != null) {
            return destacamento.getCategoriaObrera();
        }
        if (contratoCc != null && contratoCc.getCategoria() != null) {
            return contratoCc.getCategoria();
        }
        return porDefecto;
    }
}
