package com.convecsa.erp.persona.service.impl;

import com.convecsa.erp.asistencia.domain.CodigoTareo;
import com.convecsa.erp.asistencia.entity.AsistenciaRegistro;
import com.convecsa.erp.asistencia.repository.AsistenciaRegistroRepository;
import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.contrato.repository.ContratoRepository;
import com.convecsa.erp.nomina.entity.BoletaPago;
import com.convecsa.erp.nomina.repository.BoletaPagoRepository;
import com.convecsa.erp.persona.dto.PersonaFicha360DTO;
import com.convecsa.erp.persona.entity.Persona;
import com.convecsa.erp.persona.mapper.PersonaMapper;
import com.convecsa.erp.persona.repository.PersonaRepository;
import com.convecsa.erp.vacacion.domain.EstadoVacacion;
import com.convecsa.erp.vacacion.entity.VacacionSolicitud;
import com.convecsa.erp.vacacion.repository.VacacionSolicitudRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consolida en un solo DTO la información dispersa de una persona para la vista 360.
 * No calcula nada propio: reutiliza los repositorios de cada módulo.
 */
@Service
@RequiredArgsConstructor
public class PersonaFicha360Service {

    private static final int MAX_BOLETAS = 12;

    private final PersonaRepository personaRepository;
    private final PersonaMapper personaMapper;
    private final ContratoRepository contratoRepository;
    private final AsistenciaRegistroRepository asistenciaRegistroRepository;
    private final BoletaPagoRepository boletaPagoRepository;
    private final VacacionSolicitudRepository vacacionSolicitudRepository;

    @Transactional(readOnly = true)
    public PersonaFicha360DTO obtener(Long personaId) {
        Persona persona = personaRepository.findById(personaId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la persona"));
        persona.getCuentasBancarias().size();
        persona.getExperienciasLaborales().size();
        persona.getDocumentosChecklist().size();
        persona.getCelulares().size();

        return PersonaFicha360DTO.builder()
                .persona(personaMapper.toDto(persona))
                .tipoComisionAfp(persona.getTipoComisionAfp() == null
                        ? null
                        : persona.getTipoComisionAfp().name())
                .contratos(contratos(personaId))
                .asistenciaMes(asistenciaMes(personaId))
                .boletas(boletas(personaId))
                .vacaciones(vacaciones(personaId))
                .documentos(documentos(persona))
                .build();
    }

    private List<PersonaFicha360DTO.ContratoResumen> contratos(Long personaId) {
        List<Contrato> contratos = contratoRepository.findByPersonaIdOrderByIdDesc(personaId);
        List<PersonaFicha360DTO.ContratoResumen> lista = new ArrayList<>();
        for (Contrato contrato : contratos) {
            String obra = null;
            String categoria = null;
            if (contrato.getConstruccionCivil() != null) {
                if (contrato.getConstruccionCivil().getProyecto() != null) {
                    obra = contrato.getConstruccionCivil().getProyecto().getNombre();
                }
                if (contrato.getConstruccionCivil().getCategoria() != null) {
                    categoria = contrato.getConstruccionCivil().getCategoria().name();
                }
            }
            lista.add(PersonaFicha360DTO.ContratoResumen.builder()
                    .id(contrato.getId())
                    .titulo(contrato.getTitulo())
                    .regimen(regimen(contrato))
                    .tipoContrato(contrato.getCategoriaContrato() == null
                            ? null
                            : contrato.getCategoriaContrato().getLabel())
                    .fechaInicio(contrato.getFechaInicio())
                    .fechaFin(contrato.getFechaFin())
                    .sueldo(contrato.getSueldo())
                    .activo(contrato.isActivo())
                    .obra(obra)
                    .categoriaObrera(categoria)
                    .build());
        }
        return lista;
    }

    private static String regimen(Contrato contrato) {
        if (contrato.getCategoriaContrato() == null
                || contrato.getCategoriaContrato().getRegimenLaboral() == null) {
            return null;
        }
        return contrato.getCategoriaContrato().getRegimenLaboral().getLabel();
    }

    private PersonaFicha360DTO.AsistenciaMes asistenciaMes(Long personaId) {
        YearMonth mes = YearMonth.now();
        LocalDate desde = mes.atDay(1);
        LocalDate hasta = mes.atEndOfMonth();
        List<AsistenciaRegistro> registros = asistenciaRegistroRepository
                .findByPersonaIdAndFechaBetweenOrderByFechaAsc(personaId, desde, hasta);

        int computables = 0;
        int faltas = 0;
        int tardanzas = 0;
        int descansoMedico = 0;
        for (AsistenciaRegistro registro : registros) {
            CodigoTareo codigo = registro.getCodigo();
            if (codigo != null) {
                switch (codigo) {
                    case FI, LSG -> faltas++;
                    case DM -> descansoMedico++;
                    case SM -> {
                        continue;
                    }
                    default -> computables++;
                }
            }
            if (registro.getMinutosTardanza() > 0) {
                tardanzas++;
            }
        }
        return PersonaFicha360DTO.AsistenciaMes.builder()
                .anio(mes.getYear())
                .mes(mes.getMonthValue())
                .diasComputables(computables)
                .faltas(faltas)
                .tardanzas(tardanzas)
                .diasDescansoMedico(descansoMedico)
                .build();
    }

    private List<PersonaFicha360DTO.BoletaResumen> boletas(Long personaId) {
        List<BoletaPago> boletas = boletaPagoRepository
                .findUltimasPorPersona(personaId, PageRequest.of(0, MAX_BOLETAS));
        List<PersonaFicha360DTO.BoletaResumen> lista = new ArrayList<>();
        for (BoletaPago boleta : boletas) {
            lista.add(PersonaFicha360DTO.BoletaResumen.builder()
                    .id(boleta.getId())
                    .anio(boleta.getPeriodo() == null ? 0 : boleta.getPeriodo().getAnio())
                    .mes(boleta.getPeriodo() == null ? 0 : boleta.getPeriodo().getMes())
                    .totalHaberes(boleta.getTotalHaberes())
                    .totalDescuentos(boleta.getTotalDescuentos())
                    .neto(boleta.getNeto())
                    .afp(boleta.getAfp() == null ? null : boleta.getAfp().getLabel())
                    .build());
        }
        return lista;
    }

    private PersonaFicha360DTO.VacacionesResumen vacaciones(Long personaId) {
        List<VacacionSolicitud> solicitudes = vacacionSolicitudRepository
                .findByPersonaIdOrderByFechaInicioDesc(personaId);
        int solicitados = 0;
        int aprobados = 0;
        List<PersonaFicha360DTO.VacacionItem> items = new ArrayList<>();
        for (VacacionSolicitud solicitud : solicitudes) {
            if (solicitud.getEstado() == EstadoVacacion.PENDIENTE) {
                solicitados += solicitud.getDiasSolicitados();
            }
            if (solicitud.getEstado() == EstadoVacacion.APROBADA) {
                aprobados += solicitud.getDiasSolicitados();
            }
            items.add(PersonaFicha360DTO.VacacionItem.builder()
                    .id(solicitud.getId())
                    .tipo(solicitud.getTipo() == null ? null : solicitud.getTipo().name())
                    .estado(solicitud.getEstado() == null ? null : solicitud.getEstado().name())
                    .periodoInicio(solicitud.getPeriodoInicio())
                    .periodoFin(solicitud.getPeriodoFin())
                    .diasSolicitados(solicitud.getDiasSolicitados())
                    .fechaInicio(solicitud.getFechaInicio())
                    .fechaFin(solicitud.getFechaFin())
                    .build());
        }
        return PersonaFicha360DTO.VacacionesResumen.builder()
                .diasSolicitados(solicitados)
                .diasAprobados(aprobados)
                .solicitudes(items)
                .build();
    }

    private static PersonaFicha360DTO.DocumentosResumen documentos(Persona persona) {
        LocalDate vigenciaEmo = persona.getFechaVigenciaEmo();
        int conformes = 0;
        for (var documento : persona.getDocumentosChecklist()) {
            if (documento.getEstado() != null && "CONFORME".equals(documento.getEstado().name())) {
                conformes++;
            }
        }
        return PersonaFicha360DTO.DocumentosResumen.builder()
                .fechaVigenciaEmo(vigenciaEmo)
                .aptitudMedica(persona.getAptitudMedica() == null ? null : persona.getAptitudMedica().name())
                .emoVencido(vigenciaEmo != null && vigenciaEmo.isBefore(LocalDate.now()))
                .documentosConformes(conformes)
                .documentosTotal(persona.getDocumentosChecklist().size())
                .cuentasBancarias(persona.getCuentasBancarias().size())
                .experienciasLaborales(persona.getExperienciasLaborales().size())
                .build();
    }
}
