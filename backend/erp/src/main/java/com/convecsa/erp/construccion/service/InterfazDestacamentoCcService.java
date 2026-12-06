package com.convecsa.erp.construccion.service;

import com.convecsa.erp.construccion.dto.DestacamentoCcDTO;
import com.convecsa.erp.construccion.dto.DestacamentoCcRequest;
import java.time.LocalDate;
import java.util.List;

public interface InterfazDestacamentoCcService {

    List<DestacamentoCcDTO> listarPorProyecto(Long proyectoId);

    List<DestacamentoCcDTO> listarPorContrato(Long contratoId);

    DestacamentoCcDTO crear(Long proyectoId, DestacamentoCcRequest request);

    DestacamentoCcDTO actualizar(Long proyectoId, Long id, DestacamentoCcRequest request);

    void eliminar(Long proyectoId, Long id);

    String documento(Long proyectoId, Long id);
}
