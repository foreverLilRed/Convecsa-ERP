package com.convecsa.erp.construccion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.convecsa.erp.construccion.domain.AccionAuditoriaObra;
import com.convecsa.erp.construccion.domain.CadenciaPeriodoCc;
import com.convecsa.erp.construccion.domain.CategoriaObrera;
import com.convecsa.erp.construccion.domain.CodigoTareoCc;
import com.convecsa.erp.construccion.domain.EstadoPeriodoCc;
import com.convecsa.erp.construccion.dto.DestacamentoCcRequest;
import com.convecsa.erp.construccion.entity.ContratoCc;
import com.convecsa.erp.construccion.entity.DestacamentoCc;
import com.convecsa.erp.construccion.entity.PeriodoCc;
import com.convecsa.erp.construccion.entity.Proyecto;
import com.convecsa.erp.construccion.entity.TareoCcDia;
import com.convecsa.erp.construccion.repository.ContratoCcRepository;
import com.convecsa.erp.construccion.repository.DestacamentoCcRepository;
import com.convecsa.erp.construccion.repository.PeriodoCcRepository;
import com.convecsa.erp.construccion.repository.ProyectoRepository;
import com.convecsa.erp.construccion.repository.TareoCcDiaRepository;
import com.convecsa.erp.construccion.service.impl.DestacamentoCcServiceImpl;
import com.convecsa.erp.construccion.support.AuditoriaObraRegistrar;
import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.contrato.repository.ContratoRepository;
import com.convecsa.erp.contrato.repository.PlantillaContratoRepository;
import com.convecsa.erp.contrato.support.ContratoPlantillaService;
import com.convecsa.erp.persona.entity.Persona;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DestacamentoCcServiceImplTest {

    @Mock private DestacamentoCcRepository destacamentoRepository;
    @Mock private ContratoRepository contratoRepository;
    @Mock private ContratoCcRepository contratoCcRepository;
    @Mock private ProyectoRepository proyectoRepository;
    @Mock private PeriodoCcRepository periodoCcRepository;
    @Mock private TareoCcDiaRepository tareoCcDiaRepository;
    @Mock private PlantillaContratoRepository plantillaContratoRepository;
    @Mock private ContratoPlantillaService contratoPlantillaService;
    @Mock private AuditoriaObraRegistrar auditoriaObraRegistrar;

    @InjectMocks private DestacamentoCcServiceImpl servicio;

    private Proyecto obraOrigen;
    private Proyecto obraDestino;
    private Contrato contrato;
    private ContratoCc base;

    @BeforeEach
    void setUp() {
        obraOrigen = obra(1L, "OBRA DEMO");
        obraDestino = obra(2L, "LA PEÑA BLANCA");

        Persona persona = new Persona();
        persona.setId(50L);
        persona.setNombres("Juan");
        persona.setApellidos("Perez");
        persona.setNumeroDocumento("90000001");

        contrato = new Contrato();
        contrato.setId(90L);
        contrato.setPersona(persona);
        contrato.setFechaInicio(LocalDate.of(2026, 1, 1));
        contrato.setFechaFin(LocalDate.of(2026, 12, 31));

        base = new ContratoCc();
        base.setContrato(contrato);
        base.setCategoria(CategoriaObrera.OPERARIO);
        base.setProyecto(obraOrigen);
        contrato.setConstruccionCivil(base);
    }

    @Test
    void rechazaSolapeConOtroDestacamento() {
        when(proyectoRepository.findById(2L)).thenReturn(Optional.of(obraDestino));
        when(contratoRepository.findById(90L)).thenReturn(Optional.of(contrato));
        when(contratoCcRepository.findByContratoId(90L)).thenReturn(Optional.of(base));
        DestacamentoCc previo = new DestacamentoCc();
        previo.setFechaDesde(LocalDate.of(2026, 12, 1));
        previo.setFechaHasta(LocalDate.of(2026, 12, 20));
        previo.setProyecto(obraDestino);
        when(destacamentoRepository.findSolapados(eq(90L), any(), any(), anyLong()))
                .thenReturn(List.of(previo));

        DestacamentoCcRequest request = request(90L, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 28));
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> servicio.crear(2L, request));
        assertTrue(error.getMessage().contains("ya tiene un destacamento"));
        verify(destacamentoRepository, never()).save(any());
    }

    @Test
    void rechazaPeriodoOrigenCerrado() {
        when(proyectoRepository.findById(2L)).thenReturn(Optional.of(obraDestino));
        when(contratoRepository.findById(90L)).thenReturn(Optional.of(contrato));
        when(contratoCcRepository.findByContratoId(90L)).thenReturn(Optional.of(base));
        when(destacamentoRepository.findSolapados(eq(90L), any(), any(), anyLong())).thenReturn(List.of());
        PeriodoCc cerrado = periodo(obraOrigen, EstadoPeriodoCc.CERRADO);
        when(periodoCcRepository.findByProyectoIdOrderByFechaDesdeDesc(1L)).thenReturn(List.of(cerrado));

        DestacamentoCcRequest request = request(90L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> servicio.crear(2L, request));
        assertTrue(error.getMessage().contains("está cerrado"));
    }

    @Test
    void rechazaSiElDiaYaTieneTareoMarcado() {
        when(proyectoRepository.findById(2L)).thenReturn(Optional.of(obraDestino));
        when(contratoRepository.findById(90L)).thenReturn(Optional.of(contrato));
        when(contratoCcRepository.findByContratoId(90L)).thenReturn(Optional.of(base));
        when(destacamentoRepository.findSolapados(eq(90L), any(), any(), anyLong())).thenReturn(List.of());
        PeriodoCc borrador = periodo(obraOrigen, EstadoPeriodoCc.BORRADOR);
        when(periodoCcRepository.findByProyectoIdOrderByFechaDesdeDesc(1L)).thenReturn(List.of(borrador));
        when(tareoCcDiaRepository.findByPeriodoProyectoIdAndFechaBetween(eq(1L), any(), any()))
                .thenReturn(List.of(dia(borrador, CodigoTareoCc.LAB)));

        DestacamentoCcRequest request = request(90L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> servicio.crear(2L, request));
        assertTrue(error.getMessage().contains("tareo marcado"));
    }

    @Test
    void mueveLosDiasSinMarcarAlPeriodoDestino() {
        when(proyectoRepository.findById(2L)).thenReturn(Optional.of(obraDestino));
        when(contratoRepository.findById(90L)).thenReturn(Optional.of(contrato));
        when(contratoCcRepository.findByContratoId(90L)).thenReturn(Optional.of(base));
        when(destacamentoRepository.findSolapados(eq(90L), any(), any(), anyLong())).thenReturn(List.of());
        PeriodoCc borrador = periodo(obraOrigen, EstadoPeriodoCc.BORRADOR);
        when(periodoCcRepository.findByProyectoIdOrderByFechaDesdeDesc(1L)).thenReturn(List.of(borrador));
        TareoCcDia sinMarcar = dia(borrador, CodigoTareoCc.SM);
        when(tareoCcDiaRepository.findByPeriodoProyectoIdAndFechaBetween(eq(1L), any(), any()))
                .thenReturn(List.of(sinMarcar));
        when(periodoCcRepository.findByProyectoIdOrderByFechaDesdeDesc(2L)).thenReturn(List.of());
        PeriodoCc nuevo = periodo(obraDestino, EstadoPeriodoCc.BORRADOR);
        when(periodoCcRepository.save(any(PeriodoCc.class))).thenReturn(nuevo);
        when(destacamentoRepository.save(any(DestacamentoCc.class))).thenAnswer(invocation -> {
            DestacamentoCc guardado = invocation.getArgument(0);
            guardado.setId(11L);
            return guardado;
        });

        servicio.crear(2L, request(90L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)));

        assertEquals(nuevo, sinMarcar.getPeriodo());
        verify(tareoCcDiaRepository).save(sinMarcar);
        ArgumentCaptor<DestacamentoCc> captor = ArgumentCaptor.forClass(DestacamentoCc.class);
        verify(auditoriaObraRegistrar, org.mockito.Mockito.atLeast(1)).registrar(
                eq(2L), eq(AccionAuditoriaObra.DESTACAR_OBRERO),
                eq(AuditoriaObraRegistrar.ENTIDAD_TAREO), any(), any());
        verify(destacamentoRepository).save(captor.capture());
        assertEquals(obraDestino.getId(), captor.getValue().getProyecto().getId());
    }

    @Test
    void eliminarRechazaSiHayDiasMarcados() {
        DestacamentoCc destacamento = new DestacamentoCc();
        destacamento.setId(11L);
        destacamento.setContrato(contrato);
        destacamento.setProyecto(obraDestino);
        destacamento.setFechaDesde(LocalDate.of(2026, 12, 1));
        destacamento.setFechaHasta(LocalDate.of(2026, 12, 31));
        when(destacamentoRepository.findByIdAndProyectoId(11L, 2L)).thenReturn(Optional.of(destacamento));
        when(tareoCcDiaRepository.findByPeriodoProyectoIdAndFechaBetween(eq(2L), any(), any()))
                .thenReturn(List.of(dia(periodo(obraDestino, EstadoPeriodoCc.BORRADOR), CodigoTareoCc.LAB)));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> servicio.eliminar(2L, 11L));
        assertTrue(error.getMessage().contains("días de tareo marcados"));
    }

    private static DestacamentoCcRequest request(Long contratoId, LocalDate desde, LocalDate hasta) {
        DestacamentoCcRequest request = new DestacamentoCcRequest();
        request.setContratoId(contratoId);
        request.setProyectoId(2L);
        request.setFechaDesde(desde);
        request.setFechaHasta(hasta);
        request.setMotivo("Destacamento por necesidad de obra");
        return request;
    }

    private static Proyecto obra(Long id, String nombre) {
        Proyecto proyecto = new Proyecto();
        proyecto.setId(id);
        proyecto.setCodigo("OB-" + id);
        proyecto.setNombre(nombre);
        return proyecto;
    }

    private static PeriodoCc periodo(Proyecto proyecto, EstadoPeriodoCc estado) {
        PeriodoCc periodo = new PeriodoCc();
        periodo.setId(proyecto.getId() * 100);
        periodo.setProyecto(proyecto);
        periodo.setFechaDesde(LocalDate.of(2026, 12, 1));
        periodo.setFechaHasta(LocalDate.of(2026, 12, 31));
        periodo.setCadencia(CadenciaPeriodoCc.MENSUAL);
        periodo.setEstado(estado);
        return periodo;
    }

    private static TareoCcDia dia(PeriodoCc periodo, CodigoTareoCc codigo) {
        TareoCcDia dia = new TareoCcDia();
        dia.setPeriodo(periodo);
        Persona persona = new Persona();
        persona.setId(50L);
        dia.setPersona(persona);
        dia.setFecha(LocalDate.of(2026, 12, 3));
        dia.setCodigo(codigo);
        return dia;
    }
}
