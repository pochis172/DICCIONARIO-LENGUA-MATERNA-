package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.RelacionTerritorialDtos.RelacionTerritorialRequest;
import com.diccionario.lenguamaterna.dto.RelacionTerritorialDtos.RelacionTerritorialResponse;
import com.diccionario.lenguamaterna.entity.*;
import com.diccionario.lenguamaterna.repository.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class RelacionTerritorialService {

    private final RelacionTerritorialRepository relacionRepository;
    private final DepartamentoRepository departamentoRepository;
    private final PuebloComunidadRepository puebloRepository;
    private final LenguaRepository lenguaRepository;

    public RelacionTerritorialService(
        RelacionTerritorialRepository relacionRepository,
        DepartamentoRepository departamentoRepository,
        PuebloComunidadRepository puebloRepository,
        LenguaRepository lenguaRepository
    ) {
        this.relacionRepository = relacionRepository;
        this.departamentoRepository = departamentoRepository;
        this.puebloRepository = puebloRepository;
        this.lenguaRepository = lenguaRepository;
    }

    /**
     * Consulta por departamento, pueblo, lengua o cualquier combinacion de ellos.
     * Un filtro que apunta a un registro inexistente produce HTTP 404.
     */
    @Transactional(readOnly = true)
    public List<RelacionTerritorialResponse> listar(
        Long departamentoId,
        Long puebloId,
        Long lenguaId
    ) {
        if (departamentoId != null && !departamentoRepository.existsById(departamentoId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Departamento no encontrado");
        }
        if (puebloId != null && !puebloRepository.existsById(puebloId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pueblo o comunidad no encontrado");
        }
        if (lenguaId != null && !lenguaRepository.existsById(lenguaId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Lengua no encontrada");
        }

        return relacionRepository.filtrar(departamentoId, puebloId, lenguaId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    public RelacionTerritorialResponse crear(RelacionTerritorialRequest request) {
        Departamento departamento = departamentoRepository
            .findById(request.departamentoId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Departamento no encontrado"
            ));

        PuebloComunidad pueblo = puebloRepository
            .findById(request.puebloComunidadId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Pueblo o comunidad no encontrado"
            ));

        Lengua lengua = lenguaRepository
            .findById(request.lenguaId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Lengua no encontrada"
            ));

        if (relacionRepository
            .existsByDepartamentoIdAndPuebloComunidadIdAndLenguaId(
                departamento.getId(), pueblo.getId(), lengua.getId()
            )) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Esta relación territorial ya existe"
            );
        }

        String fuenteUrl = CatalogoTexto.limpiar(request.fuenteUrl());
        if (fuenteUrl != null && !(fuenteUrl.startsWith("https://") || fuenteUrl.startsWith("http://"))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La fuente debe ser una URL HTTP o HTTPS valida."
            );
        }

        RelacionTerritorial relacion = new RelacionTerritorial();
        relacion.setDepartamento(departamento);
        relacion.setPuebloComunidad(pueblo);
        relacion.setLengua(lengua);
        relacion.setFuenteNombre(CatalogoTexto.limpiar(request.fuenteNombre()));
        relacion.setFuenteUrl(fuenteUrl);
        relacion.setObservaciones(CatalogoTexto.limpiar(request.observaciones()));

        try {
            return toResponse(relacionRepository.saveAndFlush(relacion));
        } catch (DataIntegrityViolationException ex) {
            // Proteccion ante solicitudes concurrentes: la restriccion unica de BD manda.
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Esta relación territorial ya existe"
            );
        }
    }

    private RelacionTerritorialResponse toResponse(
        RelacionTerritorial relacion
    ) {
        PuebloComunidad pueblo = relacion.getPuebloComunidad();
        return new RelacionTerritorialResponse(
            relacion.getId(),
            relacion.getDepartamento().getId(),
            relacion.getDepartamento().getNombre(),
            pueblo.getId(),
            pueblo.getNombre(),
            relacion.getLengua().getId(),
            relacion.getLengua().getNombre(),
            relacion.getFuenteNombre(),
            relacion.getFuenteUrl(),
            relacion.getObservaciones(),
            relacion.getDepartamento().getCodigoDane(),
            pueblo.getTipo() == null ? null : pueblo.getTipo().name()
        );
    }
}
