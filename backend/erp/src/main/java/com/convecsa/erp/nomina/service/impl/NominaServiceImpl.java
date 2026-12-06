package com.convecsa.erp.nomina.service.impl;

import com.convecsa.erp.asistencia.domain.CodigoTareo;
import com.convecsa.erp.asistencia.domain.TipoConceptoVariableTareo;
import com.convecsa.erp.asistencia.entity.AsistenciaConceptoVariable;
import com.convecsa.erp.asistencia.entity.AsistenciaRegistro;
import com.convecsa.erp.asistencia.repository.AsistenciaConceptoVariableRepository;
import com.convecsa.erp.asistencia.repository.AsistenciaRegistroRepository;
import com.convecsa.erp.common.exception.BoletaPagoNoEncontradaException;
import com.convecsa.erp.common.exception.PeriodoNominaDuplicadoException;
import com.convecsa.erp.common.exception.PeriodoNominaNoEncontradoException;
import com.convecsa.erp.common.web.PagedResponse;
import com.convecsa.erp.contrato.entity.Contrato;
import com.convecsa.erp.contrato.repository.ContratoRepository;
import com.convecsa.erp.nomina.catalogo.Afp;
import com.convecsa.erp.nomina.domain.CodigoConcepto;
import com.convecsa.erp.nomina.domain.CategoriaConcepto;
import com.convecsa.erp.nomina.domain.EstadoBoletaPago;
import com.convecsa.erp.nomina.domain.EstadoPeriodoNomina;
import com.convecsa.erp.nomina.domain.OrigenConcepto;
import com.convecsa.erp.nomina.domain.TipoComisionAfp;
import com.convecsa.erp.nomina.dto.AfpDTO;
import com.convecsa.erp.nomina.dto.AsientoContableDTO;
import com.convecsa.erp.nomina.dto.BoletaConceptoDTO;
import com.convecsa.erp.nomina.dto.BoletaConceptoExtraRequest;
import com.convecsa.erp.nomina.dto.BoletaDocumentoHtml;
import com.convecsa.erp.nomina.dto.BoletaEnvioResumenDTO;
import com.convecsa.erp.nomina.dto.BoletaLoteRequest;
import com.convecsa.erp.nomina.dto.BoletaPagoDTO;
import com.convecsa.erp.nomina.dto.BoletaPagoResumenDTO;
import com.convecsa.erp.nomina.dto.BoletaUpdateRequest;
import com.convecsa.erp.nomina.dto.PeriodoNominaDTO;
import com.convecsa.erp.nomina.dto.PeriodoNominaRequest;
import com.convecsa.erp.nomina.dto.NominaDocumentoConfiguracionDTO;
import com.convecsa.erp.nomina.dto.NominaDocumentoConfiguracionRequest;
import com.convecsa.erp.nomina.dto.PlanillaImportResumenDTO;
import com.convecsa.erp.nomina.entity.BoletaEnvioCorreo;
import com.convecsa.erp.nomina.entity.BoletaConcepto;
import com.convecsa.erp.nomina.entity.BoletaPago;
import com.convecsa.erp.nomina.entity.NominaDocumentoConfiguracion;
import com.convecsa.erp.nomina.entity.PeriodoNomina;
import com.convecsa.erp.nomina.entity.PlantillaBoleta;
import com.convecsa.erp.nomina.repository.AfpRepository;
import com.convecsa.erp.nomina.repository.BoletaPagoRepository;
import com.convecsa.erp.nomina.repository.BoletaEnvioCorreoRepository;
import com.convecsa.erp.nomina.repository.NominaDocumentoConfiguracionRepository;
import com.convecsa.erp.nomina.repository.PeriodoNominaRepository;
import com.convecsa.erp.nomina.repository.PlantillaBoletaRepository;
import com.convecsa.erp.nomina.service.InterfazNominaService;
import com.convecsa.erp.nomina.support.BoletaAdminPlantillaService;
import com.convecsa.erp.nomina.support.AsientoContableService;
import com.convecsa.erp.nomina.support.BoletaCorreoService;
import com.convecsa.erp.nomina.support.BoletaPdfService;
import com.convecsa.erp.nomina.support.CalculoNominaService;
import com.convecsa.erp.nomina.support.PlanillaExcelExporter;
import com.convecsa.erp.nomina.support.PlanillaExcelFila;
import com.convecsa.erp.nomina.support.PlanillaExcelParser;
import com.convecsa.erp.onboarding.support.OnboardingHtmlPacket;
import com.convecsa.erp.persona.entity.Persona;
import com.convecsa.erp.persona.entity.PersonaCuentaBancaria;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NominaServiceImpl implements InterfazNominaService {

    private static final String AFP_DEFAULT = "ONP";

    private final AfpRepository afpRepository;
    private final AsistenciaRegistroRepository asistenciaRegistroRepository;
    private final AsistenciaConceptoVariableRepository conceptoVariableRepository;
    private final PeriodoNominaRepository periodoNominaRepository;
    private final BoletaPagoRepository boletaPagoRepository;
    private final ContratoRepository contratoRepository;
    private final CalculoNominaService calculoNominaService;
    private final BoletaAdminPlantillaService boletaAdminPlantillaService;
    private final BoletaPdfService boletaPdfService;
    private final BoletaCorreoService boletaCorreoService;
    private final AsientoContableService asientoContableService;
    private final NominaDocumentoConfiguracionRepository documentoConfiguracionRepository;
    private final BoletaEnvioCorreoRepository boletaEnvioCorreoRepository;
    private final PlanillaExcelExporter planillaExcelExporter;
    private final PlanillaExcelParser planillaExcelParser;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    public List<AfpDTO> listarAfp() {
        return afpRepository.findByActivoTrueOrderByIdAsc().stream()
                .map(NominaServiceImpl::toAfpDto)
                .toList();
    }

    @Override
    @Transactional
    public PeriodoNominaDTO crearPeriodo(PeriodoNominaRequest request) {
        int anio = request.getAnio();
        int mes = request.getMes();
        if (periodoNominaRepository.existsByAnioAndMes(anio, mes)) {
            throw new PeriodoNominaDuplicadoException("Ya existe un periodo para " + mes + "/" + anio);
        }
        PeriodoNomina periodo = new PeriodoNomina();
        periodo.setAnio(anio);
        periodo.setMes(mes);
        periodo.setEstado(EstadoPeriodoNomina.BORRADOR);
        periodo.setObservaciones(trimToNull(request.getObservaciones()));
        return toPeriodoDto(periodoNominaRepository.save(periodo));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<PeriodoNominaDTO> listarPeriodos(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size < 1 ? 20 : Math.min(size, 100);
        return PagedResponse.from(
                periodoNominaRepository.findAllByOrderByAnioDescMesDesc(PageRequest.of(safePage, safeSize))
                        .map(this::toPeriodoDto));
    }

    @Override
    @Transactional(readOnly = true)
    public PeriodoNominaDTO obtenerPeriodo(Long id) {
        return toPeriodoDto(cargarPeriodo(id));
    }

    @Override
    @Transactional
    public PeriodoNominaDTO generarBoletas(Long periodoId) {
        PeriodoNomina periodo = cargarPeriodo(periodoId);
        asegurarBorrador(periodo);
        exigirAsistenciaCompleta(periodo);
        YearMonth yearMonth = YearMonth.of(periodo.getAnio(), periodo.getMes());
        LocalDate inicio = yearMonth.atDay(1);
        LocalDate fin = yearMonth.atEndOfMonth();
        List<Contrato> vigentes = contratoRepository.findVigentesEnRango(inicio, fin);
        Map<Long, Contrato> porPersona = new LinkedHashMap<>();
        for (Contrato contrato : vigentes) {
            // Los contratos de construcción civil se liquidan en la planilla RCC de la obra,
            // no en la nómina administrativa: aquí no llevan boleta.
            if (contrato.getConstruccionCivil() != null) {
                continue;
            }
            Long personaId = contrato.getPersona().getId();
            porPersona.putIfAbsent(personaId, contrato);
        }
        if (porPersona.isEmpty()) {
            throw new IllegalArgumentException(
                    "No hay contratos administrativos activos vigentes en el periodo");
        }
        Afp afpDefault = afpRepository.findByCodigo(AFP_DEFAULT)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el catálogo ONP"));
        int creadas = 0;
        for (Contrato contrato : porPersona.values()) {
            Persona persona = contrato.getPersona();
            if (boletaPagoRepository.existsByPeriodoIdAndPersonaId(periodo.getId(), persona.getId())) {
                continue;
            }
            if (contrato.getSueldo() == null) {
                throw new IllegalArgumentException(
                        "El contrato de " + persona.getApellidos() + " no tiene sueldo");
            }
            BoletaPago boleta = new BoletaPago();
            boleta.setPeriodo(periodo);
            boleta.setPersona(persona);
            boleta.setContrato(contrato);
            boleta.setAfp(afpPara(persona, afpDefault));
            aplicarTareo(boleta, inicio, fin);
            boleta.setAplicaAsigFamiliar(Boolean.parseBoolean(contrato.metadata("tiene_asignacion_familiar")));
            boleta.setEstado(EstadoBoletaPago.BORRADOR);
            calculoNominaService.calcular(boleta);
            boletaPagoRepository.save(boleta);
            creadas++;
        }
        if (creadas == 0 && boletaPagoRepository.countByPeriodoId(periodo.getId()) == 0) {
            throw new IllegalArgumentException("No se generaron boletas");
        }
        return toPeriodoDto(periodo);
    }

    @Override
    @Transactional
    public PeriodoNominaDTO recalcularPeriodo(Long periodoId) {
        PeriodoNomina periodo = cargarPeriodo(periodoId);
        asegurarBorrador(periodo);
        List<BoletaPago> boletas = boletaPagoRepository.findByPeriodoId(periodo.getId());
        YearMonth yearMonth = YearMonth.of(periodo.getAnio(), periodo.getMes());
        for (BoletaPago boleta : boletas) {
            if (boleta.getEstado() != EstadoBoletaPago.BORRADOR) {
                continue;
            }
            aplicarTareo(boleta, yearMonth.atDay(1), yearMonth.atEndOfMonth());
            calculoNominaService.calcular(boleta);
        }
        return toPeriodoDto(periodo);
    }

    @Override
    @Transactional
    public PeriodoNominaDTO cerrarPeriodo(Long periodoId) {
        PeriodoNomina periodo = cargarPeriodo(periodoId);
        asegurarBorrador(periodo);
        exigirAsistenciaCompleta(periodo);
        List<BoletaPago> boletas = boletaPagoRepository.findByPeriodoId(periodo.getId());
        if (boletas.isEmpty()) {
            throw new IllegalArgumentException("No se puede cerrar un periodo sin boletas");
        }
        for (BoletaPago boleta : boletas) {
            boleta.setEstado(EstadoBoletaPago.APROBADA);
        }
        periodo.setEstado(EstadoPeriodoNomina.CERRADO);
        periodo.setClosedAt(Instant.now());
        return toPeriodoDto(periodo);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<BoletaPagoResumenDTO> listarBoletas(Long periodoId, int page, int size) {
        cargarPeriodo(periodoId);
        int safePage = Math.max(page, 0);
        int safeSize = size < 1 ? 20 : Math.min(size, 100);
        return PagedResponse.from(
                boletaPagoRepository
                        .findByPeriodoIdOrderByPersonaApellidosAscPersonaNombresAsc(
                                periodoId, PageRequest.of(safePage, safeSize))
                        .map(NominaServiceImpl::toResumenDto));
    }

    @Override
    @Transactional(readOnly = true)
    public BoletaPagoDTO obtenerBoleta(Long id) {
        return toBoletaDto(cargarBoleta(id));
    }

    @Override
    @Transactional
    public BoletaPagoDTO actualizarBoleta(Long id, BoletaUpdateRequest request) {
        BoletaPago boleta = cargarBoleta(id);
        asegurarBoletaEditable(boleta);
        aplicarActualizacionBoleta(boleta, request);
        boletaPagoRepository.saveAndFlush(boleta);
        return toBoletaDto(boleta);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportarPlanillaExcel(Long periodoId) {
        PeriodoNomina periodo = cargarPeriodo(periodoId);
        return planillaExcelExporter.exportar(periodo, boletaPagoRepository.findByPeriodoId(periodo.getId()));
    }

    @Override
    @Transactional
    public PlanillaImportResumenDTO importarPlanillaExcel(Long periodoId, byte[] contenido, String nombreOriginal) {
        PeriodoNomina periodo = cargarPeriodo(periodoId);
        asegurarBorrador(periodo);
        List<PlanillaExcelFila> filas = planillaExcelParser.parse(contenido, nombreOriginal);
        List<BoletaPago> boletas = boletaPagoRepository.findByPeriodoId(periodo.getId());
        Map<String, BoletaPago> porDni = new LinkedHashMap<>();
        for (BoletaPago boleta : boletas) {
            porDni.putIfAbsent(normalizarDni(boleta.getPersona().getNumeroDocumento()), boleta);
        }
        List<Afp> catalogoAfp = afpRepository.findByActivoTrueOrderByIdAsc();
        int aplicadas = 0;
        int errores = 0;
        int fichasActualizadas = 0;
        List<String> detalles = new ArrayList<>();
        for (PlanillaExcelFila fila : filas) {
            BoletaPago boleta = null;
            try {
                if (fila.getError() != null) {
                    throw new IllegalArgumentException(fila.getError());
                }
                boleta = porDni.get(normalizarDni(fila.getDni()));
                if (boleta == null) {
                    throw new IllegalArgumentException("No hay boleta para DNI " + fila.getDni());
                }
                asegurarBoletaEditable(boleta);
                BoletaUpdateRequest request = toUpdateRequest(fila, boleta, catalogoAfp);
                aplicarActualizacionBoleta(boleta, request);
                if (actualizarFichaPrevisional(fila, boleta)) {
                    entityManager.merge(boleta.getPersona());
                    fichasActualizadas++;
                }
                aplicadas++;
            } catch (Exception exception) {
                if (boleta != null && entityManager.contains(boleta)) {
                    entityManager.refresh(boleta);
                }
                errores++;
                String mensaje = exception.getMessage() == null ? "Error al aplicar la fila" : exception.getMessage();
                detalles.add("Fila " + fila.getFilaExcel() + ": " + mensaje);
            }
        }
        return new PlanillaImportResumenDTO(aplicadas, errores, fichasActualizadas, detalles);
    }

    @Override
    @Transactional
    public BoletaPagoDTO recalcularBoleta(Long id) {
        BoletaPago boleta = cargarBoleta(id);
        asegurarBoletaEditable(boleta);
        YearMonth yearMonth = YearMonth.of(boleta.getPeriodo().getAnio(), boleta.getPeriodo().getMes());
        aplicarTareo(boleta, yearMonth.atDay(1), yearMonth.atEndOfMonth());
        calculoNominaService.calcular(boleta);
        boletaPagoRepository.saveAndFlush(boleta);
        return toBoletaDto(boleta);
    }

    @Override
    @Transactional(readOnly = true)
    public BoletaDocumentoHtml documentoBoleta(Long id, boolean descarga, boolean imprimir) {
        BoletaPago boleta = cargarBoleta(id);
        String html = boletaAdminPlantillaService.render(boleta, cargarConfiguracionDocumento());
        if (imprimir) {
            html = OnboardingHtmlPacket.conImpresionAutomatica(html);
        } else {
            html = OnboardingHtmlPacket.conEstiloImpresion(html);
        }
        return new BoletaDocumentoHtml(html, nombreArchivo(boleta));
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] pdfBoleta(Long id) {
        return crearPdf(cargarBoleta(id), cargarConfiguracionDocumento());
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] pdfBoletas(Long periodoId, BoletaLoteRequest request) {
        PeriodoNomina periodo = cargarPeriodo(periodoId);
        List<BoletaPago> boletas = cargarBoletasParaEmision(periodo, request);
        NominaDocumentoConfiguracion configuracion = cargarConfiguracionDocumento();
        return boletaPdfService.combinar(boletas.stream()
                .map(boleta -> crearPdf(boleta, configuracion))
                .toList());
    }

    @Override
    @Transactional
    public BoletaEnvioResumenDTO enviarBoletas(Long periodoId, BoletaLoteRequest request) {
        PeriodoNomina periodo = cargarPeriodo(periodoId);
        List<BoletaPago> boletas = cargarBoletasParaEmision(periodo, request);
        NominaDocumentoConfiguracion configuracion = cargarConfiguracionDocumento();
        List<String> detalles = new ArrayList<>();
        int enviados = 0;
        int errores = 0;
        for (BoletaPago boleta : boletas) {
            Persona persona = boleta.getPersona();
            String destinatario = trimToNull(persona.getCorreo());
            String nombre = persona.getNombres() + " " + persona.getApellidos();
            BoletaEnvioCorreo auditoria = new BoletaEnvioCorreo();
            auditoria.setBoleta(boleta);
            auditoria.setDestinatario(destinatario == null ? "SIN_CORREO" : destinatario);
            try {
                if (destinatario == null) {
                    throw new IllegalArgumentException("La persona no tiene correo registrado");
                }
                byte[] pdf = crearPdf(boleta, configuracion);
                boletaCorreoService.enviar(
                        destinatario,
                        nombre,
                        configuracion.getRazonSocial(),
                        periodo.getAnio(),
                        periodo.getMes(),
                        nombreArchivoPdf(boleta),
                        pdf);
                auditoria.setEstado("ENVIADO");
                auditoria.setDetalle(null);
                enviados++;
            } catch (Exception ex) {
                auditoria.setEstado("ERROR");
                auditoria.setDetalle(limitar(ex.getMessage(), 1000));
                detalles.add(nombre + ": " + (ex.getMessage() == null ? "Error de envío" : ex.getMessage()));
                errores++;
            }
            boletaEnvioCorreoRepository.save(auditoria);
        }
        return new BoletaEnvioResumenDTO(enviados, errores, detalles);
    }

    @Override
    @Transactional(readOnly = true)
    public AsientoContableDTO obtenerAsientoContable(Long periodoId) {
        PeriodoNomina periodo = cargarPeriodo(periodoId);
        return asientoContableService.construir(periodo, boletaPagoRepository.findByPeriodoId(periodoId));
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] pdfAsientoContable(Long periodoId) {
        AsientoContableDTO asiento = obtenerAsientoContable(periodoId);
        return asientoContableService.generarPdf(asiento, cargarConfiguracionDocumento());
    }

    @Override
    @Transactional(readOnly = true)
    public NominaDocumentoConfiguracionDTO obtenerConfiguracionDocumento() {
        return toConfiguracionDto(cargarConfiguracionDocumento());
    }

    @Override
    @Transactional
    public NominaDocumentoConfiguracionDTO guardarConfiguracionDocumento(
            NominaDocumentoConfiguracionRequest request) {
        validarImagen(request.getLogoDataUrl(), "logo");
        validarImagen(request.getFirmaDataUrl(), "firma");
        NominaDocumentoConfiguracion configuracion = documentoConfiguracionRepository
                .findById(NominaDocumentoConfiguracion.ID_UNICO)
                .orElseGet(() -> {
                    NominaDocumentoConfiguracion nueva = new NominaDocumentoConfiguracion();
                    nueva.setId(NominaDocumentoConfiguracion.ID_UNICO);
                    return nueva;
                });
        configuracion.setRazonSocial(request.getRazonSocial().trim());
        configuracion.setRuc(request.getRuc().trim());
        configuracion.setDomicilio(request.getDomicilio().trim());
        configuracion.setRepresentante(trimToNull(request.getRepresentante()));
        configuracion.setLogoDataUrl(trimToNull(request.getLogoDataUrl()));
        configuracion.setFirmaDataUrl(trimToNull(request.getFirmaDataUrl()));
        return toConfiguracionDto(documentoConfiguracionRepository.save(configuracion));
    }

    private byte[] crearPdf(BoletaPago boleta, NominaDocumentoConfiguracion configuracion) {
        String html = boletaAdminPlantillaService.render(boleta, configuracion);
        return boletaPdfService.convertir(html);
    }

    private List<BoletaPago> cargarBoletasParaEmision(PeriodoNomina periodo, BoletaLoteRequest request) {
        List<Long> ids = request == null || request.getBoletaIds() == null
                ? List.of()
                : request.getBoletaIds().stream().filter(java.util.Objects::nonNull).distinct().toList();
        boolean usarFiltro = !ids.isEmpty();
        List<BoletaPago> boletas = boletaPagoRepository.findParaEmision(
                periodo.getId(), usarFiltro ? ids : List.of(-1L), usarFiltro);
        if (boletas.isEmpty()) {
            throw new IllegalArgumentException("No hay boletas seleccionadas para emitir");
        }
        if (usarFiltro && boletas.size() != ids.size()) {
            throw new IllegalArgumentException("Una o más boletas no pertenecen al periodo seleccionado");
        }
        boletas.forEach(boleta -> boleta.getPersona().getCuentasBancarias().size());
        return boletas;
    }

    private NominaDocumentoConfiguracion cargarConfiguracionDocumento() {
        return documentoConfiguracionRepository.findById(NominaDocumentoConfiguracion.ID_UNICO)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la configuración documental de nómina"));
    }

    private static NominaDocumentoConfiguracionDTO toConfiguracionDto(
            NominaDocumentoConfiguracion configuracion) {
        return new NominaDocumentoConfiguracionDTO(
                configuracion.getRazonSocial(),
                configuracion.getRuc(),
                configuracion.getDomicilio(),
                configuracion.getRepresentante(),
                configuracion.getLogoDataUrl(),
                configuracion.getFirmaDataUrl());
    }

    private static void validarImagen(String value, String nombre) {
        String imagen = trimToNull(value);
        if (imagen == null) {
            return;
        }
        if (imagen.length() > 2_800_000) {
            throw new IllegalArgumentException("La imagen de " + nombre + " no debe superar 2 MB");
        }
        if (!imagen.matches("^data:image/(png|jpeg);base64,[A-Za-z0-9+/=\\r\\n]+$")) {
            throw new IllegalArgumentException("La imagen de " + nombre + " debe ser PNG o JPG");
        }
    }

    private static String limitar(String value, int maximo) {
        if (value == null || value.length() <= maximo) {
            return value;
        }
        return value.substring(0, maximo);
    }

    private PeriodoNomina cargarPeriodo(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Debe indicar el periodo");
        }
        return periodoNominaRepository.findById(id)
                .orElseThrow(() -> new PeriodoNominaNoEncontradoException("No se encontró el periodo"));
    }

    private BoletaPago cargarBoleta(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Debe indicar la boleta");
        }
        BoletaPago boleta = boletaPagoRepository.findWithDetalleById(id)
                .orElseThrow(() -> new BoletaPagoNoEncontradaException("No se encontró la boleta"));
        boleta.getPersona().getCuentasBancarias().size();
        return boleta;
    }

    private static void asegurarBorrador(PeriodoNomina periodo) {
        if (periodo.getEstado() != EstadoPeriodoNomina.BORRADOR) {
            throw new IllegalArgumentException("El periodo ya está cerrado");
        }
    }

    private void exigirAsistenciaCompleta(PeriodoNomina periodo) {
        YearMonth yearMonth = YearMonth.of(periodo.getAnio(), periodo.getMes());
        List<AsistenciaRegistro> pendientes = asistenciaRegistroRepository
                .findByFechaBetweenOrderByPersonaApellidosAscPersonaNombresAscFechaAsc(
                        yearMonth.atDay(1), yearMonth.atEndOfMonth())
                .stream()
                .filter(registro -> registro.getCodigo() == CodigoTareo.SM)
                .toList();
        if (pendientes.isEmpty()) {
            return;
        }
        String quien = pendientes.stream()
                .map(registro -> registro.getPersona().getApellidos() + " " + registro.getPersona().getNombres())
                .distinct()
                .limit(3)
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
        throw new IllegalArgumentException(
                "Hay " + pendientes.size() + " días de asistencia sin marcar"
                        + (quien.isBlank() ? "" : " (" + quien + ")")
                        + ". Complete el tareo antes de generar o cerrar la planilla.");
    }

    private static void asegurarBoletaEditable(BoletaPago boleta) {
        if (boleta.getPeriodo().getEstado() != EstadoPeriodoNomina.BORRADOR
                || boleta.getEstado() != EstadoBoletaPago.BORRADOR) {
            throw new IllegalArgumentException("La boleta no se puede editar porque el periodo está cerrado");
        }
    }

    private void aplicarActualizacionBoleta(BoletaPago boleta, BoletaUpdateRequest request) {
        if (request.getDiasTrabajados() == null || request.getDiasTrabajados() < 0 || request.getDiasTrabajados() > 30) {
            throw new IllegalArgumentException("Días trabajados inválidos");
        }
        Afp afp = afpRepository.findById(request.getAfpId())
                .orElseThrow(() -> new IllegalArgumentException("AFP inválida"));
        boleta.setDiasTrabajados(request.getDiasTrabajados());
        boleta.setAplicaAsigFamiliar(Boolean.TRUE.equals(request.getAplicaAsigFamiliar()));
        boleta.setAfp(afp);
        boleta.getConceptos().removeIf(concepto -> concepto.getOrigen() == OrigenConcepto.MANUAL);
        List<BoletaConceptoExtraRequest> extras = request.getExtras() == null ? List.of() : request.getExtras();
        for (BoletaConceptoExtraRequest extra : extras) {
            if (extra.getCategoria() == null || extra.getLabel() == null || extra.getLabel().isBlank()) {
                throw new IllegalArgumentException("Cada concepto extra requiere categoría y nombre");
            }
            BoletaConcepto concepto = new BoletaConcepto();
            concepto.setCategoria(extra.getCategoria());
            concepto.setCodigo(CodigoConcepto.EXTRA);
            concepto.setLabel(extra.getLabel().trim());
            concepto.setMonto(extra.getMonto() == null ? BigDecimal.ZERO : extra.getMonto());
            concepto.setOrden(boleta.getConceptos().size() + 1);
            concepto.setOrigen(OrigenConcepto.MANUAL);
            boleta.addConcepto(concepto);
        }
        calculoNominaService.calcular(boleta);
    }

    private static BoletaUpdateRequest toUpdateRequest(PlanillaExcelFila fila, BoletaPago boleta, List<Afp> catalogoAfp) {
        BoletaUpdateRequest request = new BoletaUpdateRequest();
        request.setDiasTrabajados(fila.getDiasTrabajados() == null ? boleta.getDiasTrabajados() : fila.getDiasTrabajados());
        request.setAplicaAsigFamiliar(
                fila.getAplicaAsigFamiliar() == null ? boleta.isAplicaAsigFamiliar() : fila.getAplicaAsigFamiliar());
        request.setAfpId(resolverAfp(fila, boleta, catalogoAfp).getId());
        request.setExtras(fila.getExtras());
        return request;
    }

    /**
     * Resuelve la AFP de la fila combinando el régimen explícito y el código de AFP.
     * Sin régimen se usa el código como antes; con ONP manda la AFP marcada como ONP,
     * y con AFP se valida que el código informado sea de una AFP.
     */
    static Afp resolverAfp(PlanillaExcelFila fila, BoletaPago boleta, List<Afp> catalogo) {
        String regimen = fila.getRegimenPrevisional();
        if (regimen == null) {
            return resolverAfp(fila.getAfp(), boleta.getAfp(), catalogo);
        }
        if (regimen.equals("ONP")) {
            return catalogo.stream()
                    .filter(Afp::isEsOnp)
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No hay AFP ONP activa en el catálogo"));
        }
        Afp porCodigo = afpPorCodigo(fila.getAfp(), catalogo);
        Afp afp = porCodigo == null ? boleta.getAfp() : porCodigo;
        if (afp == null || afp.isEsOnp()) {
            throw new IllegalArgumentException(
                    "El régimen AFP requiere una AFP válida; indique el código en la columna afp");
        }
        return afp;
    }

    private static Afp afpPorCodigo(String valor, List<Afp> catalogo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String needle = valor.trim();
        return catalogo.stream()
                .filter(afp -> afp.getCodigo().equalsIgnoreCase(needle) || afp.getLabel().equalsIgnoreCase(needle))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("AFP inválida: " + valor));
    }

    private static Afp resolverAfp(String valor, Afp actual, List<Afp> catalogo) {
        if (valor == null || valor.isBlank()) {
            if (actual == null) {
                throw new IllegalArgumentException("AFP inválida");
            }
            return actual;
        }
        return afpPorCodigo(valor, catalogo);
    }

    /**
     * Actualiza la ficha del trabajador con los datos previsionales de la fila.
     * Solo toca lo que venga informado, para no pisar la ficha con celdas vacías.
     */
    static boolean actualizarFichaPrevisional(PlanillaExcelFila fila, BoletaPago boleta) {
        Persona persona = boleta.getPersona();
        boolean cambio = false;
        if (fila.getCuspp() != null && !fila.getCuspp().equals(persona.getCuspp())) {
            persona.setCuspp(fila.getCuspp());
            cambio = true;
        }
        String tipo = tipoComisionDe(fila);
        if (tipo != null) {
            TipoComisionAfp nuevo = TipoComisionAfp.valueOf(tipo);
            if (persona.getTipoComisionAfp() != nuevo) {
                persona.setTipoComisionAfp(nuevo);
                cambio = true;
            }
        }
        if (boleta.getAfp() != null && fila.getRegimenPrevisional() != null) {
            String codigo = boleta.getAfp().getCodigo();
            if (!codigo.equals(persona.getPension())) {
                persona.setPension(codigo);
                cambio = true;
            }
        }
        return cambio;
    }

    private static String tipoComisionDe(PlanillaExcelFila fila) {
        return fila.getTipoComisionAfp();
    }

    private static String normalizarDni(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private PeriodoNominaDTO toPeriodoDto(PeriodoNomina periodo) {
        long cantidad = boletaPagoRepository.countByPeriodoId(periodo.getId());
        BigDecimal totalNeto = boletaPagoRepository.sumNetoByPeriodoId(periodo.getId());
        return new PeriodoNominaDTO(
                periodo.getId(),
                periodo.getAnio(),
                periodo.getMes(),
                periodo.getEstado(),
                periodo.getObservaciones(),
                periodo.getCreatedAt(),
                periodo.getClosedAt(),
                cantidad,
                totalNeto == null ? BigDecimal.ZERO : totalNeto);
    }

    private static BoletaPagoResumenDTO toResumenDto(BoletaPago boleta) {
        Persona persona = boleta.getPersona();
        Contrato contrato = boleta.getContrato();
        return new BoletaPagoResumenDTO(
                boleta.getId(),
                persona.getId(),
                persona.getNombres(),
                persona.getApellidos(),
                persona.getNumeroDocumento(),
                contrato == null ? null : contrato.metadata("cargo"),
                boleta.getAfp() == null ? null : boleta.getAfp().getLabel(),
                boleta.getDiasTrabajados(),
                boleta.getTotalHaberes(),
                boleta.getTotalDescuentos(),
                boleta.getNeto(),
                boleta.getEstado());
    }

    private static BoletaPagoDTO toBoletaDto(BoletaPago boleta) {
        Persona persona = boleta.getPersona();
        Contrato contrato = boleta.getContrato();
        PersonaCuentaBancaria cuenta = cuentaPrincipal(persona);
        PeriodoNomina periodo = boleta.getPeriodo();
        Afp afp = boleta.getAfp();
        return new BoletaPagoDTO(
                boleta.getId(),
                periodo.getId(),
                periodo.getAnio(),
                periodo.getMes(),
                persona.getId(),
                persona.getNombres(),
                persona.getApellidos(),
                persona.getNumeroDocumento(),
                contrato == null ? null : contrato.metadata("cargo"),
                cuenta == null || cuenta.getBanco() == null ? null : cuenta.getBanco().name(),
                cuenta == null ? null : cuenta.getCci(),
                afp == null ? null : afp.getId(),
                afp == null ? null : afp.getCodigo(),
                afp == null ? null : afp.getLabel(),
                boleta.getDiasTrabajados(),
                boleta.isAplicaAsigFamiliar(),
                boleta.getTotalHaberes(),
                boleta.getTotalDescuentos(),
                boleta.getTotalAportesEmpleador(),
                boleta.getNeto(),
                boleta.getEstado(),
                boleta.getConceptos().stream().map(NominaServiceImpl::toConceptoDto).toList(),
                boleta.getCreatedAt(),
                boleta.getUpdatedAt());
    }

    private static BoletaConceptoDTO toConceptoDto(BoletaConcepto concepto) {
        return new BoletaConceptoDTO(
                concepto.getId(),
                concepto.getCategoria(),
                concepto.getCodigo(),
                concepto.getLabel(),
                concepto.getMonto(),
                concepto.getOrden(),
                concepto.getOrigen());
    }

    private void aplicarTareo(BoletaPago boleta, LocalDate inicio, LocalDate fin) {
        boleta.getConceptos().removeIf(concepto -> concepto.getOrigen() == OrigenConcepto.TAREO);
        List<AsistenciaRegistro> registros = asistenciaRegistroRepository
                .findByPersonaIdAndFechaBetweenOrderByFechaAsc(boleta.getPersona().getId(), inicio, fin);
        List<AsistenciaRegistro> computables = registros.stream()
                .filter(registro -> registro.getCodigo() != CodigoTareo.SM)
                .toList();
        long descuentosDia = computables.stream()
                .map(AsistenciaRegistro::getCodigo)
                .filter(codigo -> codigo == CodigoTareo.FI || codigo == CodigoTareo.LSG)
                .count();
        boleta.setDiasTrabajados(Math.max(0, 30 - (int) descuentosDia));

        BigDecimal valorHora = boleta.getContrato().getSueldo()
                .divide(new BigDecimal("240"), 8, java.math.RoundingMode.HALF_UP);
        int extras25 = computables.stream().mapToInt(AsistenciaRegistro::getMinutosExtras25).sum();
        int extras35 = computables.stream().mapToInt(AsistenciaRegistro::getMinutosExtras35).sum();
        int tardanzas = computables.stream().mapToInt(AsistenciaRegistro::getMinutosTardanza).sum();
        agregarTareo(boleta, CategoriaConcepto.HABER, "Horas extras 25% (" + extras25 + " min)",
                valorHora.multiply(BigDecimal.valueOf(extras25)).divide(new BigDecimal("60"), 2, java.math.RoundingMode.HALF_UP)
                        .multiply(new BigDecimal("1.25")));
        agregarTareo(boleta, CategoriaConcepto.HABER, "Horas extras 35% (" + extras35 + " min)",
                valorHora.multiply(BigDecimal.valueOf(extras35)).divide(new BigDecimal("60"), 2, java.math.RoundingMode.HALF_UP)
                        .multiply(new BigDecimal("1.35")));
        agregarTareo(boleta, CategoriaConcepto.DESCUENTO, "Tardanzas (" + tardanzas + " min)",
                valorHora.multiply(BigDecimal.valueOf(tardanzas)).divide(new BigDecimal("60"), 2, java.math.RoundingMode.HALF_UP));

        conceptoVariableRepository.findByAnioAndMesAndPersonaIdOrderByIdAsc(
                        boleta.getPeriodo().getAnio(), boleta.getPeriodo().getMes(), boleta.getPersona().getId())
                .forEach(concepto -> agregarTareo(
                        boleta,
                        categoriaConcepto(concepto.getTipo()),
                        etiquetaConcepto(concepto),
                        concepto.getMonto()));
    }

    private static void agregarTareo(BoletaPago boleta, CategoriaConcepto categoria, String etiqueta, BigDecimal monto) {
        if (monto == null || monto.signum() == 0) {
            return;
        }
        BoletaConcepto concepto = new BoletaConcepto();
        concepto.setCategoria(categoria);
        concepto.setCodigo(CodigoConcepto.EXTRA);
        concepto.setLabel(etiqueta);
        concepto.setMonto(monto);
        concepto.setOrden(boleta.getConceptos().size() + 1);
        concepto.setOrigen(OrigenConcepto.TAREO);
        boleta.addConcepto(concepto);
    }

    private static CategoriaConcepto categoriaConcepto(TipoConceptoVariableTareo tipo) {
        return switch (tipo) {
            case ADELANTO_QUINCENA, CUOTA_SINDICAL, DESCUENTO_JUDICIAL, OTRO_DESCUENTO -> CategoriaConcepto.DESCUENTO;
            default -> CategoriaConcepto.HABER;
        };
    }

    private static String etiquetaConcepto(AsistenciaConceptoVariable concepto) {
        String base = switch (concepto.getTipo()) {
            case COMISION -> "Comisión";
            case TRABAJO_NOCTURNO -> "Trabajo nocturno (sobretasa 35%)";
            case ASIGNACION_ALIMENTACION -> "Asignación de alimentación";
            case ADELANTO_QUINCENA -> "Adelanto de quincena";
            case CUOTA_SINDICAL -> "Cuota sindical";
            case DESCUENTO_JUDICIAL -> "Descuento judicial";
            case OTRO_INGRESO -> "Otro ingreso";
            case OTRO_DESCUENTO -> "Otro descuento";
        };
        return concepto.getDetalle() == null || concepto.getDetalle().isBlank() ? base : base + ": " + concepto.getDetalle();
    }

    private static AfpDTO toAfpDto(Afp afp) {
        return new AfpDTO(
                afp.getId(),
                afp.getCodigo(),
                afp.getLabel(),
                afp.getAporteObligatorio(),
                afp.getComisionFlujo(),
                afp.getPrimaSeguro(),
                afp.isEsOnp());
    }

    private Afp afpPara(Persona persona, Afp fallback) {
        String pension = persona.getPension();
        if (pension == null || pension.isBlank()) {
            return fallback;
        }
        String buscado = pension.trim();
        return afpRepository.findByActivoTrueOrderByIdAsc().stream()
                .filter(afp -> afp.getCodigo().equalsIgnoreCase(buscado)
                        || afp.getLabel().equalsIgnoreCase(buscado)
                        || afp.getLabel().toLowerCase().contains(buscado.toLowerCase()))
                .findFirst()
                .orElse(fallback);
    }

    private static PersonaCuentaBancaria cuentaPrincipal(Persona persona) {
        if (persona.getCuentasBancarias() == null || persona.getCuentasBancarias().isEmpty()) {
            return null;
        }
        return persona.getCuentasBancarias().stream()
                .filter(PersonaCuentaBancaria::isPrincipal)
                .findFirst()
                .orElse(persona.getCuentasBancarias().get(0));
    }

    private static String nombreArchivo(BoletaPago boleta) {
        String dni = boleta.getPersona().getNumeroDocumento() == null
                ? "persona"
                : boleta.getPersona().getNumeroDocumento().replaceAll("[^A-Za-z0-9]", "");
        if (dni.isBlank()) {
            dni = "persona";
        }
        PeriodoNomina periodo = boleta.getPeriodo();
        String mes = String.format("%02d", periodo.getMes());
        return "boleta-" + dni + "-" + periodo.getAnio() + mes + ".html";
    }

    private static String nombreArchivoPdf(BoletaPago boleta) {
        return nombreArchivo(boleta).replace(".html", ".pdf");
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
