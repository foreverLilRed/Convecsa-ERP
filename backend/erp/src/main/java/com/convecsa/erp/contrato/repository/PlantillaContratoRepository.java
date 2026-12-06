package com.convecsa.erp.contrato.repository;

import com.convecsa.erp.contrato.domain.UsoPlantilla;
import com.convecsa.erp.contrato.entity.PlantillaContrato;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlantillaContratoRepository extends JpaRepository<PlantillaContrato, Long> {

    List<PlantillaContrato> findByActivoTrueOrderByIdAsc();

    List<PlantillaContrato> findByActivoTrueAndUsoOrderByIdAsc(UsoPlantilla uso);

    boolean existsByCodigoIgnoreCase(String codigo);
}
