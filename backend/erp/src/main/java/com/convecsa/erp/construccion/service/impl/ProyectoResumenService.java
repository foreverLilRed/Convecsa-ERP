package com.convecsa.erp.construccion.service.impl;

import com.convecsa.erp.construccion.domain.EstadoPeriodoCc;
import com.convecsa.erp.construccion.domain.EstadoValorizacion;
import com.convecsa.erp.construccion.domain.SeveridadAlertaObra;
import com.convecsa.erp.construccion.dto.AlertaObraDTO;
import com.convecsa.erp.construccion.dto.ProyectoResumenDTO;
import com.convecsa.erp.construccion.entity.AvanceObra;
import com.convecsa.erp.construccion.entity.AvancePartida;
import com.convecsa.erp.construccion.entity.ContratoCc;
import com.convecsa.erp.construccion.entity.DestacamentoCc;
import com.convecsa.erp.construccion.entity.PartidaPresupuesto;
import com.convecsa.erp.construccion.entity.Proyecto;
import com.convecsa.erp.construccion.repository.AvanceObraRepository;
import com.convecsa.erp.construccion.repository.ContratoCcRepository;
import com.convecsa.erp.construccion.repository.DestacamentoCcRepository;
import com.convecsa.erp.construccion.repository.PartidaPresupuestoRepository;
import com.convecsa.erp.construccion.repository.PeriodoCcRepository;
import com.convecsa.erp.construccion.repository.ProyectoRepository;
import com.convecsa.erp.construccion.repository.TareoCcDiaRepository;
import com.convecsa.erp.construccion.repository.ValorizacionRepository;
import com.convecsa.erp.construccion.service.InterfazTransversalObraService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Calcula los indicadores que muestran las tarjetas de obra.
 *
 * <p>Trabaja en lote: {@link #resumenes(List)} recorre una sola vez las consultas
 * de mayor volumen para no hacer N llamadas por obra.
 */
@Service
@RequiredArgsConstructor
public class ProyectoResumenService {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final ProyectoRepository proyectoRepository;
    private final ContratoCcRepository contratoCcRepository;
    private final DestacamentoCcRepository destacamentoCcRepository;
    private final ValorizacionRepository valorizacionRepository;
    private final PeriodoCcRepository periodoCcRepository;
    private final TareoCcDiaRepository tareoCcDiaRepository;
    private final AvanceObraRepository avanceObraRepository;
    private final PartidaPresupuestoRepository partidaPresupuestoRepository;
    private final InterfazTransversalObraService transversalService;

    @Transactional(readOnly = true)
    public List<ProyectoResumenDTO> resumenes(List<Long> proyectoIds) {
        List<ProyectoResumenDTO> lista = new ArrayList<>();
        if (proyectoIds == null || proyectoIds.isEmpty()) {
            return lista;
        }
        LocalDate hoy = LocalDate.now();
        for (Long proyectoId : proyectoIds) {
            proyectoRepository.findById(proyectoId)
                    .ifPresent(proyecto -> lista.add(resumen(proyecto, hoy)));
        }
        return lista;
    }

    @Transactional(readOnly = true)
    public ProyectoResumenDTO resumen(Long proyectoId) {
        Proyecto proyecto = proyectoRepository.findById(proyectoId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el proyecto"));
        return resumen(proyecto, LocalDate.now());
    }

    private ProyectoResumenDTO resumen(Proyecto proyecto, LocalDate hoy) {
        Long proyectoId = proyecto.getId();
        Set<Long> personas = new HashSet<>();
        for (ContratoCc contratoCc : contratoCcRepository.findActivosByProyectoId(proyectoId)) {
            personas.add(contratoCc.getContrato().getPersona().getId());
        }
        for (DestacamentoCc destacamento : destacamentoCcRepository.findByProyectoId(proyectoId)) {
            if (!destacamento.getFechaHasta().isBefore(hoy)) {
                personas.add(destacamento.getContrato().getPersona().getId());
            }
        }

        List<AlertaObraDTO> alertas = alertas(proyectoId);
        int criticas = (int) alertas.stream()
                .filter(alerta -> alerta.getSeveridad() == SeveridadAlertaObra.CRITICAL)
                .count();

        int pendientes = valorizacionRepository
                .findByProyectoIdAndEstado(proyectoId, EstadoValorizacion.PRESENTADA).size()
                + valorizacionRepository
                        .findByProyectoIdAndEstado(proyectoId, EstadoValorizacion.OBSERVADA).size();

        int borradores = periodoCcRepository
                .findByProyectoIdAndEstado(proyectoId, EstadoPeriodoCc.BORRADOR).size();

        return ProyectoResumenDTO.builder()
                .proyectoId(proyectoId)
                .obrerosActivos(personas.size())
                .alertas(alertas.size())
                .alertasCriticas(criticas)
                .avanceMesPct(avanceMes(proyectoId, hoy))
                .valorizacionesPendientes(pendientes)
                .periodosBorrador(borradores)
                .ultimoTareo(tareoCcDiaRepository.findUltimaFechaByProyectoId(proyectoId))
                .build();
    }

    private BigDecimal avanceMes(Long proyectoId, LocalDate hoy) {
        AvanceObra avance = avanceObraRepository
                .findByProyectoIdAndAnioAndMes(proyectoId, hoy.getYear(), hoy.getMonthValue())
                .orElse(null);
        if (avance == null || avance.getItems() == null || avance.getItems().isEmpty()) {
            return null;
        }
        Map<Long, BigDecimal> precioPorPartida = new ConcurrentHashMap<>();
        BigDecimal pesoTotal = BigDecimal.ZERO;
        BigDecimal pesoAvanzado = BigDecimal.ZERO;
        for (AvancePartida item : avance.getItems()) {
            if (item.getPartida() == null) {
                continue;
            }
            BigDecimal precio = precioPorPartida.computeIfAbsent(
                    item.getPartida().getId(),
                    id -> precioUnitario(id));
            BigDecimal meta = valor(item.getMetradoMeta());
            if (meta.signum() <= 0 || precio.signum() <= 0) {
                continue;
            }
            BigDecimal avance_ = valor(item.getMetradoAcumulado());
            pesoTotal = pesoTotal.add(meta.multiply(precio));
            pesoAvanzado = pesoAvanzado.add(avance_.min(meta).multiply(precio));
        }
        if (pesoTotal.signum() <= 0) {
            return null;
        }
        return pesoAvanzado.multiply(CIEN).divide(pesoTotal, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal precioUnitario(Long partidaId) {
        return partidaPresupuestoRepository.findById(partidaId)
                .map(PartidaPresupuesto::getPrecioUnitario)
                .map(this::valor)
                .orElse(BigDecimal.ZERO);
    }

    private List<AlertaObraDTO> alertas(Long proyectoId) {
        try {
            List<AlertaObraDTO> lista = transversalService.listarAlertas(proyectoId);
            return lista == null ? List.of() : lista;
        } catch (RuntimeException exception) {
            // Una obra sin presupuesto o sin almacén no debe romper la grilla.
            return List.of();
        }
    }

    private BigDecimal valor(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }
}
