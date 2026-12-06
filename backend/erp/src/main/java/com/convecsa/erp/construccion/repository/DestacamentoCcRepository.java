package com.convecsa.erp.construccion.repository;

import com.convecsa.erp.construccion.entity.DestacamentoCc;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DestacamentoCcRepository extends JpaRepository<DestacamentoCc, Long> {

    @EntityGraph(attributePaths = {
            "contrato",
            "contrato.persona",
            "contrato.categoriaContrato",
            "contrato.categoriaContrato.regimenLaboral",
            "contrato.construccionCivil",
            "contrato.construccionCivil.proyecto",
            "proyecto",
            "plantilla"
    })
    @Query("""
            select d from DestacamentoCc d
            where d.proyecto.id = :proyectoId
            order by d.fechaDesde desc, d.id desc
            """)
    List<DestacamentoCc> findByProyectoId(@Param("proyectoId") Long proyectoId);

    @EntityGraph(attributePaths = {"contrato", "contrato.persona", "proyecto", "plantilla"})
    @Query("""
            select d from DestacamentoCc d
            where d.contrato.id = :contratoId
            order by d.fechaDesde desc, d.id desc
            """)
    List<DestacamentoCc> findByContratoId(@Param("contratoId") Long contratoId);

    @EntityGraph(attributePaths = {"contrato", "contrato.persona", "contrato.categoriaContrato", "proyecto", "plantilla"})
    @Query("""
            select d from DestacamentoCc d
            where d.id = :id and d.proyecto.id = :proyectoId
            """)
    Optional<DestacamentoCc> findByIdAndProyectoId(@Param("id") Long id, @Param("proyectoId") Long proyectoId);

    @EntityGraph(attributePaths = {
            "contrato",
            "contrato.persona",
            "contrato.categoriaContrato",
            "contrato.construccionCivil",
            "contrato.construccionCivil.proyecto",
            "proyecto",
            "plantilla"
    })
    @Query("""
            select d from DestacamentoCc d
            where d.proyecto.id = :proyectoId
              and d.fechaDesde <= :hasta
              and d.fechaHasta >= :desde
            order by d.fechaDesde asc, d.id asc
            """)
    List<DestacamentoCc> findVigentesEnRango(
            @Param("proyectoId") Long proyectoId,
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta);

    @Query("""
            select d from DestacamentoCc d
            where d.contrato.id = :contratoId
              and d.id <> :excluirId
              and d.fechaDesde <= :hasta
              and d.fechaHasta >= :desde
            """)
    List<DestacamentoCc> findSolapados(
            @Param("contratoId") Long contratoId,
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta,
            @Param("excluirId") Long excluirId);

    boolean existsByContratoIdAndFechaDesdeLessThanEqualAndFechaHastaGreaterThanEqual(
            Long contratoId, LocalDate hasta, LocalDate desde);
}
