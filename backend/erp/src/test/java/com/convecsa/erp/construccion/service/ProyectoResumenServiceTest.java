package com.convecsa.erp.construccion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.convecsa.erp.construccion.domain.EstadoPeriodoCc;
import com.convecsa.erp.construccion.domain.EstadoValorizacion;
import com.convecsa.erp.construccion.domain.SeveridadAlertaObra;
import com.convecsa.erp.construccion.dto.AlertaObraDTO;
import com.convecsa.erp.construccion.dto.ProyectoResumenDTO;
import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.construccion.entity.ContratoCc;
import com.convecsa.erp.construccion.entity.DestacamentoCc;
import com.convecsa.erp.construccion.entity.PeriodoCc;
import com.convecsa.erp.construccion.entity.Proyecto;
import com.convecsa.erp.construccion.repository.AvanceObraRepository;
import com.convecsa.erp.construccion.repository.ContratoCcRepository;
import com.convecsa.erp.construccion.repository.DestacamentoCcRepository;
import com.convecsa.erp.construccion.repository.PartidaPresupuestoRepository;
import com.convecsa.erp.construccion.repository.PeriodoCcRepository;
import com.convecsa.erp.construccion.repository.ProyectoRepository;
import com.convecsa.erp.construccion.repository.TareoCcDiaRepository;
import com.convecsa.erp.construccion.repository.ValorizacionRepository;
import com.convecsa.erp.construccion.service.impl.ProyectoResumenService;
import com.convecsa.erp.construccion.service.InterfazTransversalObraService;
import com.convecsa.erp.persona.entity.Persona;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProyectoResumenServiceTest {

    @Mock private ProyectoRepository proyectoRepository;
    @Mock private ContratoCcRepository contratoCcRepository;
    @Mock private DestacamentoCcRepository destacamentoCcRepository;
    @Mock private ValorizacionRepository valorizacionRepository;
    @Mock private PeriodoCcRepository periodoCcRepository;
    @Mock private TareoCcDiaRepository tareoCcDiaRepository;
    @Mock private AvanceObraRepository avanceObraRepository;
    @Mock private PartidaPresupuestoRepository partidaPresupuestoRepository;
    @Mock private InterfazTransversalObraService transversalService;

    @InjectMocks private ProyectoResumenService servicio;

    private Proyecto proyecto;

    @BeforeEach
    void setUp() {
        proyecto = new Proyecto();
        proyecto.setId(9L);
        proyecto.setCodigo("OB-09");
        proyecto.setNombre("Obra Resumen");
    }

    @Test
    void obraSinDatosDevuelveCerosYAvanceNulo() {
        when(proyectoRepository.findById(9L)).thenReturn(Optional.of(proyecto));
        when(contratoCcRepository.findActivosByProyectoId(9L)).thenReturn(List.of());
        when(destacamentoCcRepository.findByProyectoId(9L)).thenReturn(List.of());
        when(transversalService.listarAlertas(9L)).thenReturn(List.of());
        when(valorizacionRepository.findByProyectoIdAndEstado(eq(9L), any())).thenReturn(List.of());
        when(periodoCcRepository.findByProyectoIdAndEstado(eq(9L), any())).thenReturn(List.of());
        when(tareoCcDiaRepository.findUltimaFechaByProyectoId(9L)).thenReturn(null);
        when(avanceObraRepository.findByProyectoIdAndAnioAndMes(eq(9L), anyInt(), anyInt()))
                .thenReturn(Optional.empty());

        ProyectoResumenDTO resumen = servicio.resumen(9L);

        assertEquals(0, resumen.getObrerosActivos());
        assertEquals(0, resumen.getAlertas());
        assertEquals(0, resumen.getValorizacionesPendientes());
        assertNull(resumen.getAvanceMesPct());
        assertNull(resumen.getUltimoTareo());
    }

    @Test
    void sumaBaseYDestacadosVigentes() {
        when(proyectoRepository.findById(9L)).thenReturn(Optional.of(proyecto));
        when(contratoCcRepository.findActivosByProyectoId(9L))
                .thenReturn(List.of(contratoCc(1L), contratoCc(2L)));
        DestacamentoCc vigente = destacamento(3L, LocalDate.now().plusDays(10));
        DestacamentoCc vencido = destacamento(4L, LocalDate.now().minusDays(1));
        when(destacamentoCcRepository.findByProyectoId(9L)).thenReturn(List.of(vigente, vencido));
        when(transversalService.listarAlertas(9L)).thenReturn(List.of(
                AlertaObraDTO.builder()
                        .codigo("UIT")
                        .severidad(SeveridadAlertaObra.WARNING)
                        .mensaje("UIT")
                        .build(),
                AlertaObraDTO.builder()
                        .codigo("STOCK")
                        .severidad(SeveridadAlertaObra.CRITICAL)
                        .mensaje("Stock")
                        .build()));
        when(valorizacionRepository.findByProyectoIdAndEstado(9L, EstadoValorizacion.PRESENTADA))
                .thenReturn(List.of());
        when(valorizacionRepository.findByProyectoIdAndEstado(9L, EstadoValorizacion.OBSERVADA))
                .thenReturn(List.of());
        when(periodoCcRepository.findByProyectoIdAndEstado(9L, EstadoPeriodoCc.BORRADOR))
                .thenReturn(List.of(new PeriodoCc()));
        when(tareoCcDiaRepository.findUltimaFechaByProyectoId(9L)).thenReturn(LocalDate.of(2026, 12, 4));
        when(avanceObraRepository.findByProyectoIdAndAnioAndMes(eq(9L), anyInt(), anyInt()))
                .thenReturn(Optional.empty());

        ProyectoResumenDTO resumen = servicio.resumen(9L);

        assertEquals(3, resumen.getObrerosActivos());
        assertEquals(2, resumen.getAlertas());
        assertEquals(1, resumen.getAlertasCriticas());
        assertEquals(1, resumen.getPeriodosBorrador());
        assertEquals(LocalDate.of(2026, 12, 4), resumen.getUltimoTareo());
    }

    @Test
    void alertasQueFallanNoRompenElResumen() {
        when(proyectoRepository.findById(9L)).thenReturn(Optional.of(proyecto));
        when(contratoCcRepository.findActivosByProyectoId(9L)).thenReturn(List.of());
        when(destacamentoCcRepository.findByProyectoId(9L)).thenReturn(List.of());
        when(transversalService.listarAlertas(9L)).thenThrow(new IllegalStateException("sin almacén"));
        when(valorizacionRepository.findByProyectoIdAndEstado(eq(9L), any())).thenReturn(List.of());
        when(periodoCcRepository.findByProyectoIdAndEstado(eq(9L), any())).thenReturn(List.of());
        when(avanceObraRepository.findByProyectoIdAndAnioAndMes(eq(9L), anyInt(), anyInt()))
                .thenReturn(Optional.empty());

        ProyectoResumenDTO resumen = servicio.resumen(9L);

        assertEquals(0, resumen.getAlertas());
        assertEquals(0, resumen.getAlertasCriticas());
    }

    private static ContratoCc contratoCc(Long personaId) {
        Persona persona = new Persona();
        persona.setId(personaId);
        Contrato contrato = new Contrato();
        contrato.setPersona(persona);
        ContratoCc cc = new ContratoCc();
        cc.setContrato(contrato);
        return cc;
    }

    private static DestacamentoCc destacamento(Long personaId, LocalDate hasta) {
        Persona persona = new Persona();
        persona.setId(personaId);
        Contrato contrato = new Contrato();
        contrato.setPersona(persona);
        DestacamentoCc destacamento = new DestacamentoCc();
        destacamento.setContrato(contrato);
        destacamento.setFechaDesde(LocalDate.now().minusDays(5));
        destacamento.setFechaHasta(hasta);
        return destacamento;
    }
}
