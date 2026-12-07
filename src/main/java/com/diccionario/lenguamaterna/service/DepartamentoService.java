package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.DepartamentoDtos.DepartamentoRequest;
import com.diccionario.lenguamaterna.dto.DepartamentoDtos.DepartamentoResponse;
import com.diccionario.lenguamaterna.dto.DepartamentoDtos.RegionNaturalResponse;
import com.diccionario.lenguamaterna.entity.Departamento;
import com.diccionario.lenguamaterna.entity.Region;
import com.diccionario.lenguamaterna.repository.DepartamentoRepository;
import com.diccionario.lenguamaterna.repository.RegionRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

@Service
@Transactional
public class DepartamentoService {

    private final DepartamentoRepository departamentoRepository;
    private final RegionRepository regionRepository;

    public DepartamentoService(
        DepartamentoRepository departamentoRepository,
        RegionRepository regionRepository
    ) {
        this.departamentoRepository = departamentoRepository;
        this.regionRepository = regionRepository;
    }

    @Transactional(readOnly = true)
    public List<DepartamentoResponse> listar() {
        return listar(null);
    }

    /** Lista los departamentos; si regionId no es nulo, solo los de esa region. */
    @Transactional(readOnly = true)
    public List<DepartamentoResponse> listar(Long regionId) {
        List<Departamento> departamentos;
        if (regionId == null) {
            departamentos = departamentoRepository.findAllByOrderByNombreAsc();
        } else {
            if (!regionRepository.existsById(regionId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Región no encontrada");
            }
            departamentos = departamentoRepository.findByRegionId(regionId);
        }
        return departamentos.stream().map(this::toResponse).toList();
    }

    /** Solo las seis regiones naturales (las que tienen codigo natural). */
    @Transactional(readOnly = true)
    public List<RegionNaturalResponse> regionesNaturales() {
        return regionRepository.findByCodigoIsNotNullOrderByNombreAsc()
            .stream()
            .map(region -> new RegionNaturalResponse(
                region.getId(),
                region.getCodigo(),
                region.getNombre(),
                departamentoRepository.findByRegionId(region.getId()).size()
            ))
            .toList();
    }

    @Transactional(readOnly = true)
    public DepartamentoResponse buscarPorId(Long id) {
        return toResponse(obtener(id));
    }

    public DepartamentoResponse crear(DepartamentoRequest request) {
        String nombre = request.nombre().trim();

        if (departamentoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe un departamento con ese nombre"
            );
        }

        Departamento departamento = new Departamento();
        departamento.setTipoEntidad(Departamento.TIPO_DEPARTAMENTO);
        aplicarDatos(departamento, request);
        return guardar(departamento);
    }

    public DepartamentoResponse actualizar(Long id, DepartamentoRequest request) {
        Departamento departamento = obtener(id);
        String nombre = request.nombre().trim();

        if (departamentoRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Ya existe otro departamento con ese nombre"
            );
        }

        aplicarDatos(departamento, request);
        return guardar(departamento);
    }

    private DepartamentoResponse guardar(Departamento departamento) {
        try {
            return toResponse(departamentoRepository.saveAndFlush(departamento));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El departamento entra en conflicto con un registro existente"
            );
        }
    }

    private Departamento obtener(Long id) {
        return departamentoRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Departamento no encontrado"
            ));
    }

    private void aplicarDatos(
        Departamento departamento,
        DepartamentoRequest request
    ) {
        List<Region> regionesEncontradas =
            regionRepository.findAllById(request.regionIds());

        if (regionesEncontradas.size() !=
            new HashSet<>(request.regionIds()).size()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Una o más regiones naturales no existen"
            );
        }

        departamento.setNombre(request.nombre().trim());
        departamento.setDescripcionGeografica(
            CatalogoTexto.limpiar(request.descripcionGeografica())
        );
        departamento.setRegiones(new HashSet<>(regionesEncontradas));
    }

    private DepartamentoResponse toResponse(Departamento departamento) {
        List<Region> regiones = departamento.getRegiones()
            .stream()
            .sorted(Comparator.comparing(Region::getNombre, String.CASE_INSENSITIVE_ORDER))
            .toList();

        return new DepartamentoResponse(
            departamento.getId(),
            departamento.getNombre(),
            departamento.getDescripcionGeografica(),
            regiones.stream().map(Region::getId).toList(),
            regiones.stream().map(Region::getNombre).toList(),
            departamento.getCodigoDane(),
            departamento.getTipoEntidad()
        );
    }
}
