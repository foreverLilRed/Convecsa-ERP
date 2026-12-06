package com.convecsa.erp.persona.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.convecsa.erp.asistencia.domain.CodigoTareo;
import com.convecsa.erp.asistencia.entity.AsistenciaRegistro;
import com.convecsa.erp.asistencia.repository.AsistenciaRegistroRepository;
import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.contrato.repository.ContratoRepository;
import com.convecsa.erp.nomina.catalogo.Afp;
import com.convecsa.erp.nomina.entity.BoletaPago;
import com.convecsa.erp.nomina.entity.PeriodoNomina;
import com.convecsa.erp.nomina.repository.BoletaPagoRepository;
import com.convecsa.erp.persona.domain.EstadoDocumentoChecklist;
import com.convecsa.erp.persona.dto.PersonaFicha360DTO;
import com.convecsa.erp.persona.entity.Persona;
import com.convecsa.erp.persona.entity.PersonaDocumentoChecklist;
import com.convecsa.erp.persona.mapper.PersonaMapper;
import com.convecsa.erp.persona.repository.PersonaRepository;
import com.convecsa.erp.vacacion.domain.EstadoVacacion;
import com.convecsa.erp.vacacion.domain.TipoVacacion;
import com.convecsa.erp.vacacion.entity.VacacionSolicitud;
import com.convecsa.erp.vacacion.repository.VacacionSolicitudRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PersonaFicha360ServiceTest {

    @Mock private PersonaRepository personaRepository;
    @Mock private PersonaMapper personaMapper;
    @Mock private ContratoRepository contratoRepository;
    @Mock private AsistenciaRegistroRepository asistenciaRegistroRepository;
    @Mock private BoletaPagoRepository boletaPagoRepository;
    @Mock private VacacionSolicitudRepository vacacionSolicitudRepository;

    @InjectMocks private PersonaFicha360Service servicio;

    private Persona persona;

    @BeforeEach
    void setUp() {
        persona = new Persona();
        persona.setNombres("ANA");
        persona.setApellidos("PEREZ");
        persona.setNumeroDocumento("90000001");
        when(personaRepository.findById(1L)).thenReturn(Optional.of(persona));
        when(personaMapper.toDto(any())).thenReturn(null);
        when(contratoRepository.findByPersonaIdOrderByIdDesc(1L)).thenReturn(List.of());
        when(asistenciaRegistroRepository.findByPersonaIdAndFechaBetweenOrderByFechaAsc(anyLong(), any(), any()))
                .thenReturn(List.of());
        when(boletaPagoRepository.findUltimasPorPersona(anyLong(), any())).thenReturn(List.of());
        when(vacacionSolicitudRepository.findByPersonaIdOrderByFechaInicioDesc(1L)).thenReturn(List.of());
    }

    @Test
    void personaSinHistorialDevuelveListasVacias() {
        PersonaFicha360DTO ficha = servicio.obtener(1L);

        assertTrue(ficha.getContratos().isEmpty());
        assertTrue(ficha.getBoletas().isEmpty());
        assertTrue(ficha.getVacaciones().getSolicitudes().isEmpty());
        assertEquals(0, ficha.getVacaciones().getDiasAprobados());
        assertEquals(0, ficha.getAsistenciaMes().getDiasComputables());
        assertFalse(ficha.getDocumentos().isEmoVencido());
    }

    @Test
    void asistenciaCuentaComputablesFaltasTardanzasYDescansoMedico() {
        List<AsistenciaRegistro> registros = new ArrayList<>();
        registros.add(registro(CodigoTareo.A, 0));
        registros.add(registro(CodigoTareo.A, 5));
        registros.add(registro(CodigoTareo.FI, 0));
        registros.add(registro(CodigoTareo.DM, 0));
        registros.add(registro(CodigoTareo.SM, 0));
        when(asistenciaRegistroRepository.findByPersonaIdAndFechaBetweenOrderByFechaAsc(anyLong(), any(), any()))
                .thenReturn(registros);

        PersonaFicha360DTO.AsistenciaMes mes = servicio.obtener(1L).getAsistenciaMes();

        assertEquals(2, mes.getDiasComputables());
        assertEquals(1, mes.getFaltas());
        assertEquals(1, mes.getTardanzas());
        assertEquals(1, mes.getDiasDescansoMedico());
    }

    @Test
    void boletasSeMapeanConPeriodoYAfp() {
        BoletaPago boleta = new BoletaPago();
        boleta.setId(7L);
        PeriodoNomina periodo = new PeriodoNomina();
        periodo.setAnio(2026);
        periodo.setMes(10);
        boleta.setPeriodo(periodo);
        Afp afp = new Afp();
        afp.setLabel("AFP Integra");
        boleta.setAfp(afp);
        boleta.setTotalHaberes(new BigDecimal("2500.00"));
        boleta.setTotalDescuentos(new BigDecimal("300.00"));
        boleta.setNeto(new BigDecimal("2200.00"));
        when(boletaPagoRepository.findUltimasPorPersona(anyLong(), any())).thenReturn(List.of(boleta));

        List<PersonaFicha360DTO.BoletaResumen> boletas = servicio.obtener(1L).getBoletas();

        assertEquals(1, boletas.size());
        assertEquals(2026, boletas.get(0).getAnio());
        assertEquals(10, boletas.get(0).getMes());
        assertEquals("AFP Integra", boletas.get(0).getAfp());
        assertEquals(0, new BigDecimal("2200.00").compareTo(boletas.get(0).getNeto()));
    }

    @Test
    void vacacionesSeparanPendientesDeAprobadas() {
        when(vacacionSolicitudRepository.findByPersonaIdOrderByFechaInicioDesc(1L))
                .thenReturn(List.of(vacacion(EstadoVacacion.PENDIENTE, 5), vacacion(EstadoVacacion.APROBADA, 15)));

        PersonaFicha360DTO.VacacionesResumen vacaciones = servicio.obtener(1L).getVacaciones();

        assertEquals(5, vacaciones.getDiasSolicitados());
        assertEquals(15, vacaciones.getDiasAprobados());
        assertEquals(2, vacaciones.getSolicitudes().size());
    }

    @Test
    void emoVencidoYDocumentosConformes() {
        persona.setFechaVigenciaEmo(LocalDate.now().minusDays(10));
        persona.getDocumentosChecklist().add(documento(EstadoDocumentoChecklist.CONFORME));
        persona.getDocumentosChecklist().add(documento(EstadoDocumentoChecklist.PENDIENTE));

        PersonaFicha360DTO.DocumentosResumen documentos = servicio.obtener(1L).getDocumentos();

        assertTrue(documentos.isEmoVencido());
        assertEquals(1, documentos.getDocumentosConformes());
        assertEquals(2, documentos.getDocumentosTotal());
    }

    private static AsistenciaRegistro registro(CodigoTareo codigo, int minutosTardanza) {
        AsistenciaRegistro registro = new AsistenciaRegistro();
        registro.setCodigo(codigo);
        registro.setMinutosTardanza(minutosTardanza);
        return registro;
    }

    private static VacacionSolicitud vacacion(EstadoVacacion estado, int dias) {
        VacacionSolicitud solicitud = new VacacionSolicitud();
        solicitud.setId((long) dias);
        solicitud.setTipo(TipoVacacion.ORDINARIA);
        solicitud.setEstado(estado);
        solicitud.setDiasSolicitados(dias);
        solicitud.setFechaInicio(LocalDate.of(2026, 7, 1));
        solicitud.setFechaFin(LocalDate.of(2026, 7, dias));
        return solicitud;
    }

    private static PersonaDocumentoChecklist documento(EstadoDocumentoChecklist estado) {
        PersonaDocumentoChecklist documento = new PersonaDocumentoChecklist();
        documento.setEstado(estado);
        return documento;
    }
}
