package com.convecsa.erp.construccion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.convecsa.erp.common.exception.ProyectoCodigoDuplicadoException;
import com.convecsa.erp.construccion.domain.AccionAuditoriaObra;
import com.convecsa.erp.construccion.domain.CategoriaObrera;
import com.convecsa.erp.construccion.domain.CodigoTareoCc;
import com.convecsa.erp.construccion.domain.EstadoObra;
import com.convecsa.erp.construccion.domain.EstadoPeriodoCc;
import com.convecsa.erp.construccion.domain.EstadoVersionPresupuesto;
import com.convecsa.erp.construccion.domain.RolResponsableObra;
import com.convecsa.erp.construccion.domain.TipoRecursoApu;
import com.convecsa.erp.construccion.domain.TipoVersionPresupuesto;
import com.convecsa.erp.construccion.dto.ApuPartidaDTO;
import com.convecsa.erp.construccion.dto.ApuPartidaRequest;
import com.convecsa.erp.construccion.dto.ComparativoPresupuestoDTO;
import com.convecsa.erp.construccion.dto.PartidaPresupuestoDTO;
import com.convecsa.erp.construccion.dto.PartidaPresupuestoRequest;
import com.convecsa.erp.construccion.dto.PersonalObraDTO;
import com.convecsa.erp.construccion.dto.PresupuestoDTO;
import com.convecsa.erp.construccion.dto.PresupuestoVersionRequest;
import com.convecsa.erp.construccion.dto.TareoCcDiaDTO;
import com.convecsa.erp.construccion.dto.TareoCcGuardarRequest;
import com.convecsa.erp.construccion.dto.ProyectoDTO;
import com.convecsa.erp.construccion.dto.ProyectoRequest;
import com.convecsa.erp.construccion.dto.ProyectoResponsableRequest;
import com.convecsa.erp.construccion.entity.ApuPartida;
import com.convecsa.erp.construccion.entity.BoletaCc;
import com.convecsa.erp.construccion.entity.CcParametroAnual;
import com.convecsa.erp.construccion.entity.ContratoCc;
import com.convecsa.erp.construccion.entity.CuadrillaMiembro;
import com.convecsa.erp.construccion.entity.CuadrillaObra;
import com.convecsa.erp.construccion.entity.PartidaPresupuesto;
import com.convecsa.erp.construccion.entity.PeriodoCc;
import com.convecsa.erp.construccion.entity.PresupuestoVersion;
import com.convecsa.erp.construccion.entity.Proyecto;
import com.convecsa.erp.construccion.entity.TareoCcDia;
import com.convecsa.erp.construccion.repository.BoletaCcRepository;
import com.convecsa.erp.construccion.repository.CcParametroAnualRepository;
import com.convecsa.erp.construccion.repository.ContratoCcRepository;
import com.convecsa.erp.construccion.repository.DestacamentoCcRepository;
import com.convecsa.erp.construccion.repository.CuadrillaMiembroRepository;
import com.convecsa.erp.construccion.repository.CuadrillaObraRepository;
import com.convecsa.erp.construccion.repository.PartidaPresupuestoRepository;
import com.convecsa.erp.construccion.repository.PeriodoCcRepository;
import com.convecsa.erp.construccion.repository.TareoCcDiaRepository;
import com.convecsa.erp.construccion.entity.ImputacionEquipo;
import com.convecsa.erp.construccion.entity.ValeSalida;
import com.convecsa.erp.construccion.entity.ValeSalidaItem;
import com.convecsa.erp.construccion.repository.ImputacionEquipoRepository;
import com.convecsa.erp.construccion.repository.PresupuestoVersionRepository;
import com.convecsa.erp.construccion.repository.ProyectoRepository;
import com.convecsa.erp.construccion.repository.ProyectoResponsableRepository;
import com.convecsa.erp.construccion.repository.SubcontratoAvanceRepository;
import com.convecsa.erp.construccion.repository.ValeSalidaItemRepository;
import com.convecsa.erp.construccion.service.impl.ConstruccionServiceImpl;
import com.convecsa.erp.construccion.support.AuditoriaObraRegistrar;
import com.convecsa.erp.construccion.support.PresupuestoExcelExporter;
import com.convecsa.erp.construccion.support.PresupuestoExcelParser;
import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.persona.entity.Persona;
import com.convecsa.erp.persona.repository.PersonaRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class ConstruccionServiceImplTest {

    @Mock
    private ProyectoRepository proyectoRepository;

    @Mock
    private ProyectoResponsableRepository proyectoResponsableRepository;

    @Mock
    private PersonaRepository personaRepository;

    @Mock
    private CcParametroAnualRepository parametroRepository;

    @Mock
    private ContratoCcRepository contratoCcRepository;

    @Mock
    private DestacamentoCcRepository destacamentoCcRepository;

    @Mock
    private PresupuestoVersionRepository presupuestoVersionRepository;

    @Mock
    private PartidaPresupuestoRepository partidaPresupuestoRepository;

    @Mock
    private PeriodoCcRepository periodoCcRepository;

    @Mock
    private TareoCcDiaRepository tareoCcDiaRepository;

    @Mock
    private BoletaCcRepository boletaCcRepository;

    @Mock
    private ValeSalidaItemRepository valeSalidaItemRepository;

    @Spy
    private PresupuestoExcelParser presupuestoExcelParser = new PresupuestoExcelParser();

    @Spy
    private PresupuestoExcelExporter presupuestoExcelExporter = new PresupuestoExcelExporter();

    @Mock
    private ImputacionEquipoRepository imputacionEquipoRepository;

    @Mock
    private SubcontratoAvanceRepository subcontratoAvanceRepository;

    @Mock
    private CuadrillaObraRepository cuadrillaObraRepository;

    @Mock
    private CuadrillaMiembroRepository cuadrillaMiembroRepository;

    @Mock
    private AuditoriaObraRegistrar auditoriaObraRegistrar;

    @InjectMocks
    private ConstruccionServiceImpl servicio;

    @Test
    void listarPersonalExponeFechasDeIngresoYCese() {
        Proyecto proyecto = new Proyecto();
        proyecto.setId(3L);
        when(proyectoRepository.findById(3L)).thenReturn(Optional.of(proyecto));

        Persona conCese = new Persona();
        conCese.setId(11L);
        conCese.setNombres("Ana");
        conCese.setApellidos("Rojas");
        conCese.setNumeroDocumento("87654321");
        Contrato contratoConCese = new Contrato();
        contratoConCese.setId(22L);
        contratoConCese.setPersona(conCese);
        contratoConCese.setFechaInicio(LocalDate.of(2026, 3, 10));
        contratoConCese.setFechaFin(LocalDate.of(2026, 11, 15));
        ContratoCc ccConCese = new ContratoCc();
        ccConCese.setContrato(contratoConCese);
        ccConCese.setCategoria(CategoriaObrera.OPERARIO);

        Persona vigente = new Persona();
        vigente.setId(12L);
        vigente.setNombres("Luis");
        vigente.setApellidos("Paredes");
        vigente.setNumeroDocumento("11223344");
        Contrato contratoVigente = new Contrato();
        contratoVigente.setId(23L);
        contratoVigente.setPersona(vigente);
        contratoVigente.setFechaInicio(LocalDate.of(2026, 1, 5));
        contratoVigente.setFechaFin(null);
        ContratoCc ccVigente = new ContratoCc();
        ccVigente.setContrato(contratoVigente);
        ccVigente.setCategoria(CategoriaObrera.PEON);

        when(contratoCcRepository.findActivosByProyectoId(3L)).thenReturn(List.of(ccConCese, ccVigente));

        List<PersonalObraDTO> personal = servicio.listarPersonal(3L);

        assertEquals(2, personal.size());
        assertEquals("Paredes", personal.get(0).getApellidos());
        assertEquals(LocalDate.of(2026, 1, 5), personal.get(0).getFechaIngreso());
        assertNull(personal.get(0).getFechaCese());
        assertEquals("Rojas", personal.get(1).getApellidos());
        assertEquals(LocalDate.of(2026, 3, 10), personal.get(1).getFechaIngreso());
        assertEquals(LocalDate.of(2026, 11, 15), personal.get(1).getFechaCese());
    }

    @Test
    void actualizarProyectoCambiaClienteVigenciaYEstado() {
        Proyecto proyecto = proyectoExistente();
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(proyectoRepository.existsByCodigoIgnoreCaseAndIdNot("OB-01", 7L)).thenReturn(false);
        when(proyectoRepository.save(any(Proyecto.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(parametroRepository.findByAnio(LocalDate.now().getYear())).thenReturn(Optional.of(parametrosUit()));

        ProyectoRequest request = requestBase();
        request.setNombre("Obra Norte actualizada");
        request.setClienteRazon("Cliente SAC");
        request.setClienteRuc("20123456789");
        request.setFechaInicio(LocalDate.of(2026, 2, 1));
        request.setFechaFin(LocalDate.of(2026, 11, 30));
        request.setEstadoObra(EstadoObra.PARALIZADA);
        request.setPorcentajeRetencion(new BigDecimal("10"));

        ProyectoDTO dto = servicio.actualizarProyecto(7L, request);

        assertEquals("Obra Norte actualizada", dto.getNombre());
        assertEquals("Cliente SAC", dto.getClienteRazon());
        assertEquals("20123456789", dto.getClienteRuc());
        assertEquals(LocalDate.of(2026, 2, 1), dto.getFechaInicio());
        assertEquals(LocalDate.of(2026, 11, 30), dto.getFechaFin());
        assertEquals(EstadoObra.PARALIZADA, dto.getEstadoObra());
        assertEquals(new BigDecimal("10.00"), dto.getPorcentajeRetencion());
        assertTrue(dto.isActivo());
    }

    @Test
    void actualizarProyectoRechazaCodigoDuplicado() {
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyectoExistente()));
        when(proyectoRepository.existsByCodigoIgnoreCaseAndIdNot("OB-02", 7L)).thenReturn(true);

        ProyectoRequest request = requestBase();
        request.setCodigo("ob-02");

        assertThrows(ProyectoCodigoDuplicadoException.class, () -> servicio.actualizarProyecto(7L, request));
    }

    @Test
    void actualizarProyectoInactivaLaObra() {
        Proyecto proyecto = proyectoExistente();
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(proyectoRepository.existsByCodigoIgnoreCaseAndIdNot("OB-01", 7L)).thenReturn(false);
        when(proyectoRepository.save(any(Proyecto.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(parametroRepository.findByAnio(LocalDate.now().getYear())).thenReturn(Optional.of(parametrosUit()));

        ProyectoRequest request = requestBase();
        request.setActivo(false);

        ProyectoDTO dto = servicio.actualizarProyecto(7L, request);

        assertFalse(dto.isActivo());
        assertFalse(proyecto.isActivo());
    }

    @Test
    void guardarResponsablesRechazaRolDuplicado() {
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyectoExistente()));

        ProyectoResponsableRequest primero = new ProyectoResponsableRequest();
        primero.setPersonaId(11L);
        primero.setRol(RolResponsableObra.RESIDENTE);
        ProyectoResponsableRequest segundo = new ProyectoResponsableRequest();
        segundo.setPersonaId(12L);
        segundo.setRol(RolResponsableObra.RESIDENTE);

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> servicio.guardarResponsables(7L, List.of(primero, segundo)));
        assertEquals("Hay roles de responsable duplicados", error.getMessage());
    }

    @Test
    void crearVersionPresupuestoNaceInicialEnBorrador() {
        Proyecto proyecto = proyectoExistente();
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(presupuestoVersionRepository.existsByProyectoIdAndEstado(7L, EstadoVersionPresupuesto.BORRADOR))
                .thenReturn(false);
        AtomicReference<PresupuestoVersion> guardada = new AtomicReference<>();
        when(presupuestoVersionRepository.save(any(PresupuestoVersion.class))).thenAnswer(invocation -> {
            PresupuestoVersion version = invocation.getArgument(0);
            version.setId(10L);
            version.setCreatedAt(Instant.parse("2026-11-06T20:00:00Z"));
            guardada.set(version);
            return version;
        });
        when(presupuestoVersionRepository.findByProyectoIdOrderByNumeroDesc(7L))
                .thenAnswer(invocation -> guardada.get() == null ? List.of() : List.of(guardada.get()));
        when(presupuestoVersionRepository.findByIdAndProyectoId(10L, 7L))
                .thenAnswer(invocation -> Optional.ofNullable(guardada.get()));
        when(partidaPresupuestoRepository.findByVersionIdOrderByOrdenAsc(10L)).thenReturn(List.of());
        when(partidaPresupuestoRepository.countByVersionId(10L)).thenReturn(0);

        PresupuestoDTO dto = servicio.crearVersionPresupuesto(7L, new PresupuestoVersionRequest());

        assertEquals(TipoVersionPresupuesto.INICIAL, dto.getVersion().getTipo());
        assertEquals(EstadoVersionPresupuesto.BORRADOR, dto.getVersion().getEstado());
        assertEquals(1, dto.getVersion().getNumero());
        assertEquals(10L, dto.getVersion().getId());
    }

    @Test
    void guardarPartidasDerivaPrecioUnitarioDesdeApu() {
        Proyecto proyecto = proyectoExistente();
        PresupuestoVersion version = versionBorrador(proyecto);
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(presupuestoVersionRepository.findByIdAndProyectoId(10L, 7L)).thenReturn(Optional.of(version));
        AtomicReference<PartidaPresupuesto> guardada = new AtomicReference<>();
        when(partidaPresupuestoRepository.save(any(PartidaPresupuesto.class))).thenAnswer(invocation -> {
            PartidaPresupuesto partida = invocation.getArgument(0);
            partida.setId(3L);
            guardada.set(partida);
            return partida;
        });
        when(partidaPresupuestoRepository.findByVersionIdOrderByOrdenAsc(10L))
                .thenAnswer(invocation -> guardada.get() == null ? List.of() : List.of(guardada.get()));
        when(presupuestoVersionRepository.findByProyectoIdOrderByNumeroDesc(7L)).thenReturn(List.of(version));
        when(partidaPresupuestoRepository.countByVersionId(10L)).thenReturn(1);

        PartidaPresupuestoRequest partida = new PartidaPresupuestoRequest();
        partida.setCodigo("01.01");
        partida.setDescripcion("Excavación");
        partida.setMetrado(new BigDecimal("3"));
        partida.setPrecioUnitario(new BigDecimal("99"));
        ApuPartidaRequest jornal = recursoApu(TipoRecursoApu.MANO_OBRA, "2", "10");
        ApuPartidaRequest material = recursoApu(TipoRecursoApu.MATERIAL, "1", "5");
        partida.setApu(List.of(jornal, material));

        PresupuestoDTO dto = servicio.guardarPartidasPresupuesto(7L, 10L, List.of(partida));

        assertEquals(new BigDecimal("25.00"), dto.getVersion().getPartidas().get(0).getPrecioUnitario());
        assertEquals(new BigDecimal("75.00"), dto.getVersion().getPartidas().get(0).getTotal());
        verify(auditoriaObraRegistrar).registrar(
                eq(7L),
                eq(AccionAuditoriaObra.GUARDAR_PARTIDAS),
                eq(AuditoriaObraRegistrar.ENTIDAD_PRESUPUESTO),
                eq(10L),
                any());
    }

    @Test
    void guardarPartidasRechazaVersionVigente() {
        Proyecto proyecto = proyectoExistente();
        PresupuestoVersion version = versionBorrador(proyecto);
        version.setEstado(EstadoVersionPresupuesto.VIGENTE);
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(presupuestoVersionRepository.findByIdAndProyectoId(10L, 7L)).thenReturn(Optional.of(version));

        PartidaPresupuestoRequest partida = new PartidaPresupuestoRequest();
        partida.setCodigo("01.01");
        partida.setDescripcion("Excavación");

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> servicio.guardarPartidasPresupuesto(7L, 10L, List.of(partida)));
        assertEquals("Solo se puede editar un presupuesto en borrador", error.getMessage());
    }

    @Test
    void importarPresupuestoDerivaPrecioUnitarioDesdeApu() {
        Proyecto proyecto = proyectoExistente();
        PresupuestoVersion version = versionBorrador(proyecto);
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(presupuestoVersionRepository.findByIdAndProyectoId(10L, 7L)).thenReturn(Optional.of(version));
        AtomicReference<PartidaPresupuesto> guardada = new AtomicReference<>();
        when(partidaPresupuestoRepository.save(any(PartidaPresupuesto.class))).thenAnswer(invocation -> {
            PartidaPresupuesto partida = invocation.getArgument(0);
            partida.setId(3L);
            guardada.set(partida);
            return partida;
        });
        when(partidaPresupuestoRepository.findByVersionIdOrderByOrdenAsc(10L))
                .thenAnswer(invocation -> guardada.get() == null ? List.of() : List.of(guardada.get()));
        when(presupuestoVersionRepository.findByProyectoIdOrderByNumeroDesc(7L)).thenReturn(List.of(version));
        when(partidaPresupuestoRepository.countByVersionId(10L)).thenReturn(1);

        PartidaPresupuestoDTO origen = PartidaPresupuestoDTO.builder()
                .codigo("01.01")
                .descripcion("Excavación")
                .metrado(new BigDecimal("3"))
                .precioUnitario(new BigDecimal("99"))
                .orden(0)
                .apu(List.of(
                        ApuPartidaDTO.builder()
                                .tipo(TipoRecursoApu.MANO_OBRA)
                                .descripcion("Jornal")
                                .cantidad(new BigDecimal("2"))
                                .precioUnitario(new BigDecimal("10"))
                                .parcial(new BigDecimal("20"))
                                .orden(0)
                                .build(),
                        ApuPartidaDTO.builder()
                                .tipo(TipoRecursoApu.MATERIAL)
                                .descripcion("Arena")
                                .cantidad(new BigDecimal("1"))
                                .precioUnitario(new BigDecimal("5"))
                                .parcial(new BigDecimal("5"))
                                .orden(1)
                                .build()))
                .build();
        byte[] excel = presupuestoExcelExporter.exportar(List.of(origen));
        MockMultipartFile archivo = new MockMultipartFile(
                "file", "presupuesto.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", excel);

        PresupuestoDTO dto = servicio.importarPresupuesto(7L, 10L, archivo);

        assertEquals(new BigDecimal("25.00"), dto.getVersion().getPartidas().get(0).getPrecioUnitario());
        assertEquals(new BigDecimal("75.00"), dto.getVersion().getPartidas().get(0).getTotal());
        verify(auditoriaObraRegistrar).registrar(
                eq(7L),
                eq(AccionAuditoriaObra.IMPORTAR_PRESUPUESTO),
                eq(AuditoriaObraRegistrar.ENTIDAD_PRESUPUESTO),
                eq(10L),
                any());
        verify(auditoriaObraRegistrar, never()).registrar(
                eq(7L),
                eq(AccionAuditoriaObra.GUARDAR_PARTIDAS),
                any(),
                any(),
                any());
    }

    @Test
    void guardarTareoRegistraAuditoria() {
        Proyecto proyecto = proyectoExistente();
        PeriodoCc periodo = new PeriodoCc();
        periodo.setId(4L);
        periodo.setProyecto(proyecto);
        periodo.setFechaDesde(LocalDate.of(2026, 11, 2));
        periodo.setFechaHasta(LocalDate.of(2026, 11, 8));
        periodo.setEstado(EstadoPeriodoCc.BORRADOR);
        when(periodoCcRepository.findByIdAndProyectoId(4L, 7L)).thenReturn(Optional.of(periodo));
        when(tareoCcDiaRepository.findByPeriodoIdOrderByPersonaIdAscFechaAsc(4L)).thenReturn(List.of());
        when(contratoCcRepository.findActivosByProyectoId(7L)).thenReturn(List.of());
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(parametroRepository.findByAnio(2026)).thenReturn(Optional.of(parametrosUit()));
        when(boletaCcRepository.findByPeriodoIdOrderByIdAsc(4L)).thenReturn(List.of());

        servicio.guardarTareo(7L, 4L, new TareoCcGuardarRequest());

        verify(auditoriaObraRegistrar).registrar(
                eq(7L),
                eq(AccionAuditoriaObra.GUARDAR_TAREO),
                eq(AuditoriaObraRegistrar.ENTIDAD_TAREO),
                eq(4L),
                any());
    }

    @Test
    void guardarTareoReparteHorasExtrasYAudita() {
        Proyecto proyecto = proyectoExistente();
        PeriodoCc periodo = periodoBorrador(proyecto);
        Persona persona = obrero(30L, "Perez", "Juan");
        ContratoCc contratoCc = contratoCc(persona);
        when(periodoCcRepository.findByIdAndProyectoId(4L, 7L)).thenReturn(Optional.of(periodo));
        when(tareoCcDiaRepository.findByPeriodoIdOrderByPersonaIdAscFechaAsc(4L)).thenReturn(List.of());
        when(contratoCcRepository.findActivosByProyectoId(7L)).thenReturn(List.of(contratoCc));
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(parametroRepository.findByAnio(2026)).thenReturn(Optional.of(parametrosUit()));
        when(boletaCcRepository.findByPeriodoIdOrderByIdAsc(4L)).thenReturn(List.of());

        TareoCcDiaDTO fila = TareoCcDiaDTO.builder()
                .personaId(30L)
                .fecha(LocalDate.of(2026, 11, 3))
                .horasOrd(new BigDecimal("8"))
                .he60(new BigDecimal("2"))
                .he100(new BigDecimal("1"))
                .codigo(CodigoTareoCc.LAB)
                .movilidad(true)
                .build();
        TareoCcGuardarRequest request = new TareoCcGuardarRequest();
        request.setDias(List.of(fila));

        servicio.guardarTareo(7L, 4L, request);

        ArgumentCaptor<TareoCcDia> captor = ArgumentCaptor.forClass(TareoCcDia.class);
        verify(tareoCcDiaRepository).save(captor.capture());
        TareoCcDia guardado = captor.getValue();
        assertEquals(0, new BigDecimal("2.00").compareTo(guardado.getHe60()));
        assertEquals(0, new BigDecimal("1.00").compareTo(guardado.getHe100()));
        verify(auditoriaObraRegistrar).registrar(
                eq(7L),
                eq(AccionAuditoriaObra.GUARDAR_HORAS_EXTRAS),
                eq(AuditoriaObraRegistrar.ENTIDAD_TAREO),
                eq(4L),
                contains("Perez, Juan"));
    }

    @Test
    void guardarTareoAnulaHorasExtrasEnDiaNoLaborado() {
        Proyecto proyecto = proyectoExistente();
        PeriodoCc periodo = periodoBorrador(proyecto);
        Persona persona = obrero(30L, "Perez", "Juan");
        ContratoCc contratoCc = contratoCc(persona);
        when(periodoCcRepository.findByIdAndProyectoId(4L, 7L)).thenReturn(Optional.of(periodo));
        when(tareoCcDiaRepository.findByPeriodoIdOrderByPersonaIdAscFechaAsc(4L)).thenReturn(List.of());
        when(contratoCcRepository.findActivosByProyectoId(7L)).thenReturn(List.of(contratoCc));
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(parametroRepository.findByAnio(2026)).thenReturn(Optional.of(parametrosUit()));
        when(boletaCcRepository.findByPeriodoIdOrderByIdAsc(4L)).thenReturn(List.of());

        TareoCcDiaDTO fila = TareoCcDiaDTO.builder()
                .personaId(30L)
                .fecha(LocalDate.of(2026, 11, 3))
                .horasOrd(BigDecimal.ZERO)
                .he60(new BigDecimal("2"))
                .he100(new BigDecimal("2"))
                .codigo(CodigoTareoCc.F)
                .build();
        TareoCcGuardarRequest request = new TareoCcGuardarRequest();
        request.setDias(List.of(fila));

        servicio.guardarTareo(7L, 4L, request);

        ArgumentCaptor<TareoCcDia> captor = ArgumentCaptor.forClass(TareoCcDia.class);
        verify(tareoCcDiaRepository).save(captor.capture());
        assertEquals(0, BigDecimal.ZERO.compareTo(captor.getValue().getHe60()));
        assertEquals(0, BigDecimal.ZERO.compareTo(captor.getValue().getHe100()));
    }

    @Test
    void guardarTareoRechazaHorasExtrasSobreElTope() {
        Proyecto proyecto = proyectoExistente();
        PeriodoCc periodo = periodoBorrador(proyecto);
        Persona persona = obrero(30L, "Perez", "Juan");
        ContratoCc contratoCc = contratoCc(persona);
        when(periodoCcRepository.findByIdAndProyectoId(4L, 7L)).thenReturn(Optional.of(periodo));
        when(tareoCcDiaRepository.findByPeriodoIdOrderByPersonaIdAscFechaAsc(4L)).thenReturn(List.of());
        when(contratoCcRepository.findActivosByProyectoId(7L)).thenReturn(List.of(contratoCc));
        when(parametroRepository.findByAnio(2026)).thenReturn(Optional.of(parametrosUit()));

        TareoCcDiaDTO fila = TareoCcDiaDTO.builder()
                .personaId(30L)
                .fecha(LocalDate.of(2026, 11, 3))
                .horasOrd(new BigDecimal("8"))
                .he60(new BigDecimal("3"))
                .he100(new BigDecimal("3"))
                .codigo(CodigoTareoCc.LAB)
                .build();
        TareoCcGuardarRequest request = new TareoCcGuardarRequest();
        request.setDias(List.of(fila));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> servicio.guardarTareo(7L, 4L, request));
        assertTrue(error.getMessage().contains("tope de 4.00 h"));
        assertTrue(error.getMessage().contains("Perez, Juan"));
    }

    private static PeriodoCc periodoBorrador(Proyecto proyecto) {
        PeriodoCc periodo = new PeriodoCc();
        periodo.setId(4L);
        periodo.setProyecto(proyecto);
        periodo.setFechaDesde(LocalDate.of(2026, 11, 2));
        periodo.setFechaHasta(LocalDate.of(2026, 11, 8));
        periodo.setEstado(EstadoPeriodoCc.BORRADOR);
        return periodo;
    }

    private static Persona obrero(Long id, String apellidos, String nombres) {
        Persona persona = new Persona();
        persona.setId(id);
        persona.setApellidos(apellidos);
        persona.setNombres(nombres);
        persona.setNumeroDocumento("7000000" + id);
        return persona;
    }

    private static ContratoCc contratoCc(Persona persona) {
        Contrato contrato = new Contrato();
        contrato.setId(90L);
        contrato.setPersona(persona);
        contrato.setFechaInicio(LocalDate.of(2026, 1, 1));
        ContratoCc cc = new ContratoCc();
        cc.setContrato(contrato);
        cc.setCategoria(CategoriaObrera.OPERARIO);
        return cc;
    }

    @Test
    void importarPresupuestoRechazaVersionVigente() {
        Proyecto proyecto = proyectoExistente();
        PresupuestoVersion version = versionBorrador(proyecto);
        version.setEstado(EstadoVersionPresupuesto.VIGENTE);
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(presupuestoVersionRepository.findByIdAndProyectoId(10L, 7L)).thenReturn(Optional.of(version));

        MockMultipartFile archivo = new MockMultipartFile("file", "presupuesto.xlsx", "application/octet-stream", new byte[] {1});
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> servicio.importarPresupuesto(7L, 10L, archivo));
        assertEquals("Solo se puede editar un presupuesto en borrador", error.getMessage());
    }

    @Test
    void crearVersionActualizadoCopiaPartidasDeLaVigente() {
        Proyecto proyecto = proyectoExistente();
        PresupuestoVersion vigente = versionBorrador(proyecto);
        vigente.setEstado(EstadoVersionPresupuesto.VIGENTE);
        PartidaPresupuesto origen = new PartidaPresupuesto();
        origen.setId(3L);
        origen.setVersion(vigente);
        origen.setCodigo("01.01");
        origen.setDescripcion("Excavación");
        origen.setMetrado(new BigDecimal("3.0000"));
        origen.setPrecioUnitario(new BigDecimal("25.00"));
        origen.setTotal(new BigDecimal("75.00"));
        origen.setOrden(0);
        ApuPartida apu = new ApuPartida();
        apu.setTipo(TipoRecursoApu.MANO_OBRA);
        apu.setDescripcion("Jornal");
        apu.setCantidad(new BigDecimal("2.0000"));
        apu.setPrecioUnitario(new BigDecimal("10.00"));
        apu.setParcial(new BigDecimal("20.00"));
        origen.getApu().add(apu);
        vigente.getPartidas().add(origen);

        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(presupuestoVersionRepository.existsByProyectoIdAndEstado(7L, EstadoVersionPresupuesto.BORRADOR))
                .thenReturn(false);
        when(presupuestoVersionRepository.findByProyectoIdAndEstado(7L, EstadoVersionPresupuesto.VIGENTE))
                .thenReturn(Optional.of(vigente));
        when(partidaPresupuestoRepository.findByVersionIdOrderByOrdenAsc(10L)).thenReturn(List.of(origen));
        AtomicReference<PresupuestoVersion> copia = new AtomicReference<>();
        when(presupuestoVersionRepository.save(any(PresupuestoVersion.class))).thenAnswer(invocation -> {
            PresupuestoVersion version = invocation.getArgument(0);
            version.setId(11L);
            version.setCreatedAt(Instant.parse("2026-11-06T21:00:00Z"));
            copia.set(version);
            return version;
        });
        when(presupuestoVersionRepository.findByProyectoIdOrderByNumeroDesc(7L))
                .thenReturn(List.of(vigente))
                .thenAnswer(invocation -> List.of(copia.get(), vigente));
        when(presupuestoVersionRepository.findByIdAndProyectoId(11L, 7L))
                .thenAnswer(invocation -> Optional.ofNullable(copia.get()));
        when(partidaPresupuestoRepository.findByVersionIdOrderByOrdenAsc(11L))
                .thenAnswer(invocation -> copia.get() == null ? List.of() : copia.get().getPartidas());
        when(partidaPresupuestoRepository.countByVersionId(any())).thenReturn(1);

        PresupuestoVersionRequest request = new PresupuestoVersionRequest();
        request.setTipo(TipoVersionPresupuesto.ACTUALIZADO);
        PresupuestoDTO dto = servicio.crearVersionPresupuesto(7L, request);

        assertEquals(TipoVersionPresupuesto.ACTUALIZADO, dto.getVersion().getTipo());
        assertEquals(EstadoVersionPresupuesto.BORRADOR, dto.getVersion().getEstado());
        assertEquals(2, dto.getVersion().getNumero());
        assertEquals("01.01", dto.getVersion().getPartidas().get(0).getCodigo());
        assertEquals(TipoRecursoApu.MANO_OBRA, dto.getVersion().getPartidas().get(0).getApu().get(0).getTipo());
    }

    @Test
    void comparativoPresupuestoContrastaMetaMoConBoletas() {
        Proyecto proyecto = proyectoExistente();
        proyecto.setCentroCosto("CC-OBRA");
        PresupuestoVersion vigente = versionBorrador(proyecto);
        vigente.setEstado(EstadoVersionPresupuesto.VIGENTE);
        PartidaPresupuesto partida = new PartidaPresupuesto();
        partida.setCentroCosto("CC-1");
        partida.setMetrado(new BigDecimal("2"));
        ApuPartida apu = new ApuPartida();
        apu.setTipo(TipoRecursoApu.MANO_OBRA);
        apu.setParcial(new BigDecimal("10.00"));
        partida.getApu().add(apu);

        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(presupuestoVersionRepository.findByProyectoIdAndEstado(7L, EstadoVersionPresupuesto.VIGENTE))
                .thenReturn(Optional.of(vigente));
        when(partidaPresupuestoRepository.findByVersionIdOrderByOrdenAsc(10L)).thenReturn(List.of(partida));

        PeriodoCc periodo = new PeriodoCc();
        periodo.setId(4L);
        when(periodoCcRepository.findByProyectoIdOrderByFechaDesdeDesc(7L)).thenReturn(List.of(periodo));

        Contrato contrato = new Contrato();
        contrato.setId(22L);
        BoletaCc boleta = new BoletaCc();
        boleta.setContrato(contrato);
        boleta.setTotalHaberes(new BigDecimal("8.00"));
        boleta.setTotalAportesEmpleador(new BigDecimal("2.00"));
        when(boletaCcRepository.findByPeriodoIdIn(List.of(4L))).thenReturn(List.of(boleta));
        ContratoCc contratoCc = new ContratoCc();
        contratoCc.setCentroCosto("CC-1");
        when(contratoCcRepository.findByContratoId(22L)).thenReturn(Optional.of(contratoCc));

        ComparativoPresupuestoDTO dto = servicio.comparativoPresupuesto(7L);

        assertEquals(new BigDecimal("20.00"), dto.getMetaMo());
        assertEquals(new BigDecimal("10.00"), dto.getRealMo());
        assertEquals(new BigDecimal("-10.00"), dto.getDesvio());
        assertEquals(1, dto.getCentros().size());
        assertEquals("CC-1", dto.getCentros().get(0).getCentroCosto());
        assertEquals(new BigDecimal("0.00"), dto.getMetaMaterial());
        assertEquals(new BigDecimal("0.00"), dto.getRealMaterial());
    }

    @Test
    void comparativoPresupuestoContrastaMetaMaterialConVales() {
        Proyecto proyecto = proyectoExistente();
        proyecto.setCentroCosto("CC-OBRA");
        PresupuestoVersion vigente = versionBorrador(proyecto);
        vigente.setEstado(EstadoVersionPresupuesto.VIGENTE);
        PartidaPresupuesto partida = new PartidaPresupuesto();
        partida.setCentroCosto("CC-1");
        partida.setMetrado(new BigDecimal("2"));
        ApuPartida apu = new ApuPartida();
        apu.setTipo(TipoRecursoApu.MATERIAL);
        apu.setParcial(new BigDecimal("10.00"));
        partida.getApu().add(apu);

        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(presupuestoVersionRepository.findByProyectoIdAndEstado(7L, EstadoVersionPresupuesto.VIGENTE))
                .thenReturn(Optional.of(vigente));
        when(partidaPresupuestoRepository.findByVersionIdOrderByOrdenAsc(10L)).thenReturn(List.of(partida));

        ValeSalida vale = new ValeSalida();
        vale.setCentroCosto("CC-1");
        ValeSalidaItem item = new ValeSalidaItem();
        item.setVale(vale);
        item.setCostoTotal(new BigDecimal("8.00"));
        when(valeSalidaItemRepository.findByValeAlmacenProyectoId(7L)).thenReturn(List.of(item));

        ComparativoPresupuestoDTO dto = servicio.comparativoPresupuesto(7L);

        assertEquals(new BigDecimal("20.00"), dto.getMetaMaterial());
        assertEquals(new BigDecimal("8.00"), dto.getRealMaterial());
        assertEquals(new BigDecimal("-12.00"), dto.getDesvioMaterial());
        assertEquals(new BigDecimal("0.00"), dto.getMetaMo());
    }

    @Test
    void comparativoPresupuestoContrastaMetaEquipoConImputaciones() {
        Proyecto proyecto = proyectoExistente();
        proyecto.setCentroCosto("CC-OBRA");
        PresupuestoVersion vigente = versionBorrador(proyecto);
        vigente.setEstado(EstadoVersionPresupuesto.VIGENTE);
        PartidaPresupuesto partida = new PartidaPresupuesto();
        partida.setCentroCosto("CC-1");
        partida.setMetrado(new BigDecimal("2"));
        ApuPartida apu = new ApuPartida();
        apu.setTipo(TipoRecursoApu.EQUIPO);
        apu.setParcial(new BigDecimal("10.00"));
        partida.getApu().add(apu);

        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(presupuestoVersionRepository.findByProyectoIdAndEstado(7L, EstadoVersionPresupuesto.VIGENTE))
                .thenReturn(Optional.of(vigente));
        when(partidaPresupuestoRepository.findByVersionIdOrderByOrdenAsc(10L)).thenReturn(List.of(partida));

        ImputacionEquipo imputacion = new ImputacionEquipo();
        imputacion.setCentroCosto("CC-1");
        imputacion.setCostoTotal(new BigDecimal("8.00"));
        when(imputacionEquipoRepository.findByProyectoId(7L)).thenReturn(List.of(imputacion));

        ComparativoPresupuestoDTO dto = servicio.comparativoPresupuesto(7L);

        assertEquals(new BigDecimal("20.00"), dto.getMetaEquipo());
        assertEquals(new BigDecimal("8.00"), dto.getRealEquipo());
        assertEquals(new BigDecimal("-12.00"), dto.getDesvioEquipo());
        assertEquals(new BigDecimal("0.00"), dto.getMetaMo());
        assertEquals(new BigDecimal("0.00"), dto.getMetaSubcontrato());
        assertEquals("CC-1", dto.getCentros().get(0).getCentroCosto());
        assertEquals(new BigDecimal("20.00"), dto.getCentros().get(0).getMetaEquipo());
        assertEquals(new BigDecimal("8.00"), dto.getCentros().get(0).getRealEquipo());
    }

    @Test
    void comparativoPresupuestoAgrupaRealMoPorCuadrillaActual() {
        Proyecto proyecto = proyectoExistente();
        proyecto.setCentroCosto("CC-OBRA");
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(presupuestoVersionRepository.findByProyectoIdAndEstado(7L, EstadoVersionPresupuesto.VIGENTE))
                .thenReturn(Optional.empty());

        PeriodoCc periodo = new PeriodoCc();
        periodo.setId(4L);
        when(periodoCcRepository.findByProyectoIdOrderByFechaDesdeDesc(7L)).thenReturn(List.of(periodo));

        Persona ana = new Persona();
        ana.setId(11L);
        Persona luis = new Persona();
        luis.setId(12L);
        Contrato contratoAna = new Contrato();
        contratoAna.setId(22L);
        contratoAna.setPersona(ana);
        Contrato contratoLuis = new Contrato();
        contratoLuis.setId(23L);
        contratoLuis.setPersona(luis);

        BoletaCc boletaAna = new BoletaCc();
        boletaAna.setPersona(ana);
        boletaAna.setContrato(contratoAna);
        boletaAna.setTotalHaberes(new BigDecimal("8.00"));
        boletaAna.setTotalAportesEmpleador(new BigDecimal("2.00"));
        BoletaCc boletaLuis = new BoletaCc();
        boletaLuis.setPersona(luis);
        boletaLuis.setContrato(contratoLuis);
        boletaLuis.setTotalHaberes(new BigDecimal("4.00"));
        boletaLuis.setTotalAportesEmpleador(new BigDecimal("1.00"));
        when(boletaCcRepository.findByPeriodoIdIn(List.of(4L))).thenReturn(List.of(boletaAna, boletaLuis));
        when(contratoCcRepository.findByContratoId(22L)).thenReturn(Optional.of(new ContratoCc()));
        when(contratoCcRepository.findByContratoId(23L)).thenReturn(Optional.of(new ContratoCc()));

        CuadrillaObra estructura = new CuadrillaObra();
        estructura.setId(1L);
        estructura.setCodigo("EST");
        estructura.setNombre("Estructura");
        estructura.setCentroCosto("CC-EST");
        CuadrillaObra acabados = new CuadrillaObra();
        acabados.setId(2L);
        acabados.setCodigo("ACA");
        acabados.setNombre("Acabados");
        when(cuadrillaObraRepository.findByProyectoIdOrderByCodigoAsc(7L)).thenReturn(List.of(acabados, estructura));

        CuadrillaMiembro miembroAna = new CuadrillaMiembro();
        miembroAna.setCuadrilla(estructura);
        miembroAna.setPersona(ana);
        CuadrillaMiembro miembroLuis = new CuadrillaMiembro();
        miembroLuis.setCuadrilla(acabados);
        miembroLuis.setPersona(luis);
        when(cuadrillaMiembroRepository.findByProyectoId(7L)).thenReturn(List.of(miembroAna, miembroLuis));

        ComparativoPresupuestoDTO dto = servicio.comparativoPresupuesto(7L);

        assertEquals(new BigDecimal("15.00"), dto.getRealMo());
        assertEquals(2, dto.getCuadrillas().size());
        assertEquals("ACA", dto.getCuadrillas().get(0).getCodigo());
        assertEquals(new BigDecimal("5.00"), dto.getCuadrillas().get(0).getRealMo());
        assertEquals(1, dto.getCuadrillas().get(0).getMiembros());
        assertEquals("EST", dto.getCuadrillas().get(1).getCodigo());
        assertEquals(new BigDecimal("10.00"), dto.getCuadrillas().get(1).getRealMo());
        assertEquals(1, dto.getCuadrillas().get(1).getMiembros());
    }

    @Test
    void comparativoPresupuestoSinMembresiaVaASinCuadrilla() {
        Proyecto proyecto = proyectoExistente();
        when(proyectoRepository.findById(7L)).thenReturn(Optional.of(proyecto));
        when(presupuestoVersionRepository.findByProyectoIdAndEstado(7L, EstadoVersionPresupuesto.VIGENTE))
                .thenReturn(Optional.empty());

        PeriodoCc periodo = new PeriodoCc();
        periodo.setId(4L);
        when(periodoCcRepository.findByProyectoIdOrderByFechaDesdeDesc(7L)).thenReturn(List.of(periodo));

        Contrato contrato = new Contrato();
        contrato.setId(22L);
        BoletaCc boleta = new BoletaCc();
        boleta.setContrato(contrato);
        boleta.setTotalHaberes(new BigDecimal("8.00"));
        boleta.setTotalAportesEmpleador(new BigDecimal("2.00"));
        when(boletaCcRepository.findByPeriodoIdIn(List.of(4L))).thenReturn(List.of(boleta));
        when(contratoCcRepository.findByContratoId(22L)).thenReturn(Optional.of(new ContratoCc()));
        when(cuadrillaObraRepository.findByProyectoIdOrderByCodigoAsc(7L)).thenReturn(List.of());
        when(cuadrillaMiembroRepository.findByProyectoId(7L)).thenReturn(List.of());

        ComparativoPresupuestoDTO dto = servicio.comparativoPresupuesto(7L);

        assertEquals(1, dto.getCuadrillas().size());
        assertNull(dto.getCuadrillas().get(0).getCuadrillaId());
        assertEquals("Sin cuadrilla", dto.getCuadrillas().get(0).getNombre());
        assertEquals(new BigDecimal("10.00"), dto.getCuadrillas().get(0).getRealMo());
    }

    private static Proyecto proyectoExistente() {
        Proyecto proyecto = new Proyecto();
        proyecto.setId(7L);
        proyecto.setCodigo("OB-01");
        proyecto.setNombre("Obra Norte");
        proyecto.setEstadoObra(EstadoObra.EN_EJECUCION);
        proyecto.setActivo(true);
        return proyecto;
    }

    private static ProyectoRequest requestBase() {
        ProyectoRequest request = new ProyectoRequest();
        request.setCodigo("OB-01");
        request.setNombre("Obra Norte");
        request.setEstadoObra(EstadoObra.EN_EJECUCION);
        request.setActivo(true);
        return request;
    }

    private static CcParametroAnual parametrosUit() {
        CcParametroAnual parametros = new CcParametroAnual();
        parametros.setAnio(LocalDate.now().getYear());
        parametros.setUit(new BigDecimal("5350"));
        return parametros;
    }

    private static PresupuestoVersion versionBorrador(Proyecto proyecto) {
        PresupuestoVersion version = new PresupuestoVersion();
        version.setId(10L);
        version.setProyecto(proyecto);
        version.setTipo(TipoVersionPresupuesto.INICIAL);
        version.setEstado(EstadoVersionPresupuesto.BORRADOR);
        version.setNumero(1);
        version.setCreatedAt(Instant.parse("2026-11-06T20:00:00Z"));
        return version;
    }

    private static ApuPartidaRequest recursoApu(TipoRecursoApu tipo, String cantidad, String precio) {
        ApuPartidaRequest recurso = new ApuPartidaRequest();
        recurso.setTipo(tipo);
        recurso.setDescripcion(tipo.name());
        recurso.setCantidad(new BigDecimal(cantidad));
        recurso.setPrecioUnitario(new BigDecimal(precio));
        return recurso;
    }
}
