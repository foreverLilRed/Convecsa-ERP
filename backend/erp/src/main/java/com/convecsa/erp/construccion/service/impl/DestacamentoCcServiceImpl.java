package com.convecsa.erp.construccion.service.impl;

import com.convecsa.erp.construccion.domain.AccionAuditoriaObra;
import com.convecsa.erp.construccion.domain.CadenciaPeriodoCc;
import com.convecsa.erp.construccion.domain.CodigoTareoCc;
import com.convecsa.erp.construccion.domain.EstadoPeriodoCc;
import com.convecsa.erp.construccion.dto.DestacamentoCcDTO;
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
import com.convecsa.erp.construccion.service.InterfazDestacamentoCcService;
import com.convecsa.erp.construccion.support.AuditoriaObraRegistrar;
import com.convecsa.erp.contrato.domain.UsoPlantilla;
import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.contrato.entity.PlantillaContrato;
import com.convecsa.erp.contrato.repository.ContratoRepository;
import com.convecsa.erp.contrato.repository.PlantillaContratoRepository;
import com.convecsa.erp.contrato.support.ContratoPlantillaService;
import com.convecsa.erp.onboarding.support.OnboardingHtmlPacket;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DestacamentoCcServiceImpl implements InterfazDestacamentoCcService {

    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("dd/MM");

    private final DestacamentoCcRepository destacamentoRepository;
    private final ContratoRepository contratoRepository;
    private final ContratoCcRepository contratoCcRepository;
    private final ProyectoRepository proyectoRepository;
    private final PeriodoCcRepository periodoCcRepository;
    private final TareoCcDiaRepository tareoCcDiaRepository;
    private final PlantillaContratoRepository plantillaContratoRepository;
    private final ContratoPlantillaService contratoPlantillaService;
    private final AuditoriaObraRegistrar auditoriaObraRegistrar;

    @Override
    @Transactional(readOnly = true)
    public List<DestacamentoCcDTO> listarPorProyecto(Long proyectoId) {
        return destacamentoRepository.findByProyectoId(proyectoId).stream()
                .map(DestacamentoCcServiceImpl::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DestacamentoCcDTO> listarPorContrato(Long contratoId) {
        return destacamentoRepository.findByContratoId(contratoId).stream()
                .map(DestacamentoCcServiceImpl::toDto)
                .toList();
    }

    @Override
    @Transactional
    public DestacamentoCcDTO crear(Long proyectoId, DestacamentoCcRequest request) {
        Proyecto proyecto = buscarProyecto(proyectoId);
        if (request.getProyectoId() != null && !request.getProyectoId().equals(proyectoId)) {
            throw new IllegalArgumentException("La obra destino del destacamento no coincide con la obra actual");
        }
        Contrato contrato = buscarContrato(request.getContratoId());
        ContratoCc base = contratoCcRepository.findByContratoId(contrato.getId())
                .orElseThrow(() -> new IllegalArgumentException("El contrato no es de construcción civil"));
        if (base.getProyecto() != null && base.getProyecto().getId().equals(proyectoId)) {
            throw new IllegalArgumentException("El obrero ya tiene esta obra como obra base");
        }
        validarRango(contrato, request.getFechaDesde(), request.getFechaHasta());
        validarSolape(contrato.getId(), request.getFechaDesde(), request.getFechaHasta(), null);

        DestacamentoCc destacamento = new DestacamentoCc();
        destacamento.setContrato(contrato);
        destacamento.setProyecto(proyecto);
        destacamento.setFechaDesde(request.getFechaDesde());
        destacamento.setFechaHasta(request.getFechaHasta());
        destacamento.setMotivo(request.getMotivo().trim());
        destacamento.setCentroCosto(blankToNull(request.getCentroCosto()));
        destacamento.setCategoriaObrera(request.getCategoriaObrera());
        destacamento.setPlantilla(plantillaDe(request.getPlantillaId()));
        destacamento.setFechaEmision(LocalDate.now());
        destacamento.setCiudadEmision(blankToNull(request.getCiudadEmision()));
        List<TareoCcDia> dias = diasMoviables(base, destacamento);
        DestacamentoCc guardado = destacamentoRepository.save(destacamento);
        moverDias(base, guardado, dias);
        registrarAuditoria(base, guardado, "Destacó obrero");
        return toDto(guardado);
    }

    @Override
    @Transactional
    public DestacamentoCcDTO actualizar(Long proyectoId, Long id, DestacamentoCcRequest request) {
        DestacamentoCc destacamento = buscarDestacamento(proyectoId, id);
        Contrato contrato = destacamento.getContrato();
        validarRango(contrato, request.getFechaDesde(), request.getFechaHasta());
        validarSolape(contrato.getId(), request.getFechaDesde(), request.getFechaHasta(), id);

        LocalDate desdeAnterior = destacamento.getFechaDesde();
        LocalDate hastaAnterior = destacamento.getFechaHasta();
        destacamento.setFechaDesde(request.getFechaDesde());
        destacamento.setFechaHasta(request.getFechaHasta());
        if (request.getMotivo() != null && !request.getMotivo().isBlank()) {
            destacamento.setMotivo(request.getMotivo().trim());
        }
        destacamento.setCentroCosto(blankToNull(request.getCentroCosto()));
        destacamento.setCategoriaObrera(request.getCategoriaObrera());
        if (request.getPlantillaId() != null) {
            destacamento.setPlantilla(plantillaDe(request.getPlantillaId()));
        }
        destacamento.setCiudadEmision(blankToNull(request.getCiudadEmision()));
        DestacamentoCc guardado = destacamentoRepository.save(destacamento);

        boolean ampliado = guardado.getFechaDesde().isBefore(desdeAnterior)
                || guardado.getFechaHasta().isAfter(hastaAnterior);
        if (ampliado) {
            ContratoCc base = contratoCcRepository.findByContratoId(contrato.getId()).orElse(null);
            if (base != null) {
                moverDias(base, guardado, diasMoviables(base, guardado));
            }
        }
        registrarAuditoria(destacamento.getContrato().getConstruccionCivil(), guardado, "Actualizó destacamento");
        return toDto(guardado);
    }

    @Override
    @Transactional
    public void eliminar(Long proyectoId, Long id) {
        DestacamentoCc destacamento = buscarDestacamento(proyectoId, id);
        List<TareoCcDia> dias = diasDelRango(destacamento);
        boolean marcados = dias.stream().anyMatch(dia -> dia.getCodigo() != CodigoTareoCc.SM);
        if (marcados) {
            throw new IllegalArgumentException(
                    "El destacamento tiene días de tareo marcados. Finalícelo en lugar de eliminarlo.");
        }
        devolverTareo(destacamento, dias);
        destacamentoRepository.delete(destacamento);
        registrarAuditoria(destacamento.getContrato().getConstruccionCivil(), destacamento, "Anuló destacamento");
    }

    @Override
    @Transactional(readOnly = true)
    public String documento(Long proyectoId, Long id) {
        DestacamentoCc destacamento = buscarDestacamento(proyectoId, id);
        Contrato contrato = destacamento.getContrato();
        contrato.getPersona().getNombres();
        Map<String, String> extras = new LinkedHashMap<>();
        ContratoCc base = contrato.getConstruccionCivil();
        extras.put("obra_destino", destacamento.getProyecto().getNombre());
        extras.put("obra_origen", base == null || base.getProyecto() == null
                ? ""
                : base.getProyecto().getNombre());
        extras.put("destacamento_desde", fechaTexto(destacamento.getFechaDesde()));
        extras.put("destacamento_hasta", fechaTexto(destacamento.getFechaHasta()));
        extras.put("motivo_destacamento", destacamento.getMotivo());
        PlantillaContrato plantilla = destacamento.getPlantilla();
        String html = plantilla == null || plantilla.getPlantilla() == null || plantilla.getPlantilla().isBlank()
                ? plantillaPorDefecto()
                : plantilla.getPlantilla();
        String render = contratoPlantillaService.render(html, contrato.getPersona(), contrato, extras);
        return OnboardingHtmlPacket.conEstiloImpresion(render);
    }

    /**
     * Valida que los días del rango en la obra base puedan moverse al proyecto destino.
     * Devuelve esos días para reasignarlos después de guardar el destacamento.
     */
    private List<TareoCcDia> diasMoviables(ContratoCc base, DestacamentoCc destacamento) {
        Long personaId = destacamento.getContrato().getPersona().getId();
        Long origenId = base.getProyecto() == null ? null : base.getProyecto().getId();
        if (origenId == null) {
            return List.of();
        }
        List<PeriodoCc> origen = periodosQueIntersectan(
                origenId, destacamento.getFechaDesde(), destacamento.getFechaHasta());
        exigirPeriodosEditables(origen, "origen");
        List<TareoCcDia> dias = tareoCcDiaRepository.findByPeriodoProyectoIdAndFechaBetween(
                        origenId, destacamento.getFechaDesde(), destacamento.getFechaHasta())
                .stream()
                .filter(dia -> dia.getPersona().getId().equals(personaId))
                .toList();
        Optional<TareoCcDia> marcado = dias.stream()
                .filter(dia -> dia.getCodigo() != CodigoTareoCc.SM)
                .findFirst();
        if (marcado.isPresent()) {
            TareoCcDia dia = marcado.get();
            throw new IllegalArgumentException(
                    "El obrero tiene tareo marcado el " + dia.getFecha() + " en "
                            + dia.getPeriodo().getProyecto().getNombre()
                            + ". Ajuste el tareo antes de destacarlo.");
        }
        return dias;
    }

    private void moverDias(ContratoCc base, DestacamentoCc destacamento, List<TareoCcDia> dias) {
        if (dias.isEmpty()) {
            return;
        }
        List<PeriodoCc> origen = periodosQueIntersectan(
                base.getProyecto().getId(), destacamento.getFechaDesde(), destacamento.getFechaHasta());
        PeriodoCc destino = asegurarPeriodoDestino(destacamento, origen);
        for (TareoCcDia dia : dias) {
            dia.setPeriodo(destino);
            tareoCcDiaRepository.save(dia);
        }
    }

    private void devolverTareo(DestacamentoCc destacamento, List<TareoCcDia> dias) {
        ContratoCc base = destacamento.getContrato().getConstruccionCivil();
        Proyecto origen = base == null ? null : base.getProyecto();
        if (origen == null || dias.isEmpty()) {
            return;
        }
        List<PeriodoCc> periodosOrigen = periodosQueIntersectan(
                origen.getId(), destacamento.getFechaDesde(), destacamento.getFechaHasta());
        exigirPeriodosEditables(periodosOrigen, "origen");
        PeriodoCc destino = periodosOrigen.isEmpty() ? null : periodosOrigen.get(0);
        if (destino == null) {
            return;
        }
        for (TareoCcDia dia : dias) {
            dia.setPeriodo(destino);
            tareoCcDiaRepository.save(dia);
        }
    }

    private PeriodoCc asegurarPeriodoDestino(DestacamentoCc destacamento, List<PeriodoCc> origen) {
        Long proyectoId = destacamento.getProyecto().getId();
        List<PeriodoCc> existentes = periodosQueIntersectan(
                proyectoId, destacamento.getFechaDesde(), destacamento.getFechaHasta());
        if (!existentes.isEmpty()) {
            exigirPeriodosEditables(existentes, "destino");
            return existentes.get(0);
        }
        CadenciaPeriodoCc cadencia = origen.isEmpty() || origen.get(0).getCadencia() == null
                ? CadenciaPeriodoCc.MENSUAL
                : origen.get(0).getCadencia();
        PeriodoCc periodo = new PeriodoCc();
        periodo.setProyecto(destacamento.getProyecto());
        periodo.setFechaDesde(destacamento.getFechaDesde());
        periodo.setFechaHasta(destacamento.getFechaHasta());
        periodo.setNroSemana(destacamento.getFechaDesde()
                .get(java.time.temporal.WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear()));
        periodo.setCadencia(cadencia);
        periodo.setEstado(EstadoPeriodoCc.BORRADOR);
        return periodoCcRepository.save(periodo);
    }

    private void exigirPeriodosEditables(List<PeriodoCc> periodos, String lado) {
        for (PeriodoCc periodo : periodos) {
            if (periodo.getEstado() == EstadoPeriodoCc.CERRADO) {
                throw new IllegalArgumentException(
                        "El periodo " + periodo.getFechaDesde() + " a " + periodo.getFechaHasta()
                                + " de " + periodo.getProyecto().getNombre() + " está cerrado ("
                                + lado + "). Créelo de nuevo antes de mover al obrero.");
            }
        }
    }

    private List<PeriodoCc> periodosQueIntersectan(Long proyectoId, LocalDate desde, LocalDate hasta) {
        List<PeriodoCc> periodo = new ArrayList<>();
        for (PeriodoCc item : periodoCcRepository.findByProyectoIdOrderByFechaDesdeDesc(proyectoId)) {
            if (!item.getFechaHasta().isBefore(desde) && !item.getFechaDesde().isAfter(hasta)) {
                periodo.add(item);
            }
        }
        return periodo;
    }

    private List<TareoCcDia> diasDelRango(DestacamentoCc destacamento) {
        return tareoCcDiaRepository.findByPeriodoProyectoIdAndFechaBetween(
                        destacamento.getProyecto().getId(),
                        destacamento.getFechaDesde(),
                        destacamento.getFechaHasta())
                .stream()
                .filter(dia -> dia.getPersona().getId().equals(destacamento.getContrato().getPersona().getId()))
                .toList();
    }

    private void validarRango(Contrato contrato, LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) {
            throw new IllegalArgumentException("El rango del destacamento no es válido");
        }
        if (contrato.getFechaInicio() != null && desde.isBefore(contrato.getFechaInicio())) {
            throw new IllegalArgumentException("El destacamento no puede iniciar antes del contrato");
        }
        if (contrato.getFechaFin() != null && hasta.isAfter(contrato.getFechaFin())) {
            throw new IllegalArgumentException("El destacamento no puede terminar después del contrato");
        }
    }

    private void validarSolape(Long contratoId, LocalDate desde, LocalDate hasta, Long excluirId) {
        List<DestacamentoCc> solapados = destacamentoRepository.findSolapados(
                contratoId, desde, hasta, excluirId == null ? -1L : excluirId);
        if (!solapados.isEmpty()) {
            DestacamentoCc primero = solapados.get(0);
            throw new IllegalArgumentException(
                    "El obrero ya tiene un destacamento del " + primero.getFechaDesde()
                            + " al " + primero.getFechaHasta() + " en " + primero.getProyecto().getNombre());
        }
    }

    private void registrarAuditoria(ContratoCc base, DestacamentoCc destacamento, String accion) {
        String detalle = destacamento.getContrato().getPersona().getApellidos() + ", "
                + destacamento.getContrato().getPersona().getNombres()
                + " · " + DIA_MES.format(destacamento.getFechaDesde())
                + " a " + DIA_MES.format(destacamento.getFechaHasta())
                + " · " + (base == null || base.getProyecto() == null ? "sin obra base" : base.getProyecto().getNombre())
                + " -> " + destacamento.getProyecto().getNombre();
        auditoriaObraRegistrar.registrar(
                destacamento.getProyecto().getId(),
                AccionAuditoriaObra.DESTACAR_OBRERO,
                AuditoriaObraRegistrar.ENTIDAD_TAREO,
                destacamento.getId(),
                accion + " · " + detalle);
        if (base != null && base.getProyecto() != null
                && !base.getProyecto().getId().equals(destacamento.getProyecto().getId())) {
            auditoriaObraRegistrar.registrar(
                    base.getProyecto().getId(),
                    AccionAuditoriaObra.DESTACAR_OBRERO,
                    AuditoriaObraRegistrar.ENTIDAD_TAREO,
                    destacamento.getId(),
                    accion + " · " + detalle);
        }
    }

    private Contrato buscarContrato(Long id) {
        return contratoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el contrato"));
    }

    private Proyecto buscarProyecto(Long id) {
        return proyectoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el proyecto"));
    }

    private DestacamentoCc buscarDestacamento(Long proyectoId, Long id) {
        return destacamentoRepository.findByIdAndProyectoId(id, proyectoId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el destacamento"));
    }

    private PlantillaContrato plantillaDe(Long plantillaId) {
        if (plantillaId == null) {
            return plantillaContratoRepository.findByActivoTrueAndUsoOrderByIdAsc(UsoPlantilla.DESTACAMENTO)
                    .stream()
                    .findFirst()
                    .orElse(null);
        }
        return plantillaContratoRepository.findById(plantillaId)
                .orElseThrow(() -> new IllegalArgumentException("Plantilla inválida"));
    }

    private static String plantillaPorDefecto() {
        return "<html><head><meta charset=\"utf-8\"/></head><body>"
                + "<h2>Anexo de destacamento</h2>"
                + "<p>Por medio del presente, la empresa comunica al trabajador "
                + "{{trabajador_nombres}} {{trabajador_apellidos}}, identificado con documento "
                + "{{trabajador_numero_documento}}, que prestará servicios en la obra "
                + "{{obra_destino}} desde el {{destacamento_desde}} hasta el {{destacamento_hasta}}.</p>"
                + "<p>Motivo: {{motivo_destacamento}}</p>"
                + "</body></html>";
    }

    private static String fechaTexto(LocalDate fecha) {
        return fecha == null ? "" : DIA_MES.format(fecha) + "/" + fecha.getYear();
    }

    private static DestacamentoCcDTO toDto(DestacamentoCc destacamento) {
        Contrato contrato = destacamento.getContrato();
        ContratoCc base = contrato.getConstruccionCivil();
        Proyecto proyecto = destacamento.getProyecto();
        PlantillaContrato plantilla = destacamento.getPlantilla();
        return DestacamentoCcDTO.builder()
                .id(destacamento.getId())
                .contratoId(contrato.getId())
                .personaId(contrato.getPersona().getId())
                .personaNombres(contrato.getPersona().getNombres())
                .personaApellidos(contrato.getPersona().getApellidos())
                .numeroDocumento(contrato.getPersona().getNumeroDocumento())
                .proyectoId(proyecto.getId())
                .proyectoCodigo(proyecto.getCodigo())
                .proyectoNombre(proyecto.getNombre())
                .proyectoOrigenId(base == null || base.getProyecto() == null ? null : base.getProyecto().getId())
                .proyectoOrigenNombre(base == null || base.getProyecto() == null ? null : base.getProyecto().getNombre())
                .fechaDesde(destacamento.getFechaDesde())
                .fechaHasta(destacamento.getFechaHasta())
                .motivo(destacamento.getMotivo())
                .centroCosto(destacamento.getCentroCosto())
                .categoriaObrera(destacamento.getCategoriaObrera())
                .plantillaId(plantilla == null ? null : plantilla.getId())
                .plantillaCodigo(plantilla == null ? null : plantilla.getCodigo())
                .fechaEmision(destacamento.getFechaEmision())
                .ciudadEmision(destacamento.getCiudadEmision())
                .estado(estadoDe(destacamento))
                .build();
    }

    private static String estadoDe(DestacamentoCc destacamento) {
        LocalDate hoy = LocalDate.now();
        if (hoy.isBefore(destacamento.getFechaDesde())) {
            return "PROGRAMADO";
        }
        if (hoy.isAfter(destacamento.getFechaHasta())) {
            return "VENCIDO";
        }
        return "VIGENTE";
    }

    private static String blankToNull(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
