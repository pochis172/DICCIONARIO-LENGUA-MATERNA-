package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.PuebloComunidadDtos.PuebloComunidadRequest;
import com.diccionario.lenguamaterna.dto.PuebloComunidadDtos.PuebloComunidadResponse;
import com.diccionario.lenguamaterna.entity.PuebloComunidad;
import com.diccionario.lenguamaterna.entity.TipoPuebloComunidad;
import com.diccionario.lenguamaterna.repository.PuebloComunidadRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class PuebloComunidadService {

    private final PuebloComunidadRepository repository;

    public PuebloComunidadService(PuebloComunidadRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<PuebloComunidadResponse> listar() {
        return listar(null);
    }

    /** Lista el catalogo; si tipo no es nulo, filtra por clasificacion. */
    @Transactional(readOnly = true)
    public List<PuebloComunidadResponse> listar(String tipo) {
        TipoPuebloComunidad filtro = tipo == null || tipo.isBlank() ? null : parseTipo(tipo);
        return repository.findAllByOrderByNombreAsc()
                .stream()
                .filter(p -> filtro == null || filtro == p.getTipo())
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PuebloComunidadResponse buscarPorId(Long id) {
        return toResponse(obtenerEntidad(id));
    }

    @Transactional
    public PuebloComunidadResponse crear(PuebloComunidadRequest request) {
        String nombre = normalizar(request.nombre());

        validarNombre(nombre);
        validarDuplicado(nombre, null);

        PuebloComunidad entidad = new PuebloComunidad(nombre);
        entidad.setTipo(request.tipo() == null ? TipoPuebloComunidad.PUEBLO_INDIGENA : request.tipo());
        aplicarDatosOpcionales(entidad, request);

        try {
            return toResponse(repository.saveAndFlush(entidad));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un registro con ese nombre."
            );
        }
    }

    @Transactional
    public PuebloComunidadResponse actualizar(
            Long id,
            PuebloComunidadRequest request
    ) {
        PuebloComunidad entidad = obtenerEntidad(id);
        String nombre = normalizar(request.nombre());

        validarNombre(nombre);
        validarDuplicado(nombre, id);

        entidad.setNombre(nombre);
        if (request.tipo() != null) {
            entidad.setTipo(request.tipo());
        }
        aplicarDatosOpcionales(entidad, request);

        try {
            return toResponse(repository.saveAndFlush(entidad));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un registro con ese nombre."
            );
        }
    }

    /** Los campos opcionales solo se modifican cuando se envian. */
    private void aplicarDatosOpcionales(PuebloComunidad entidad, PuebloComunidadRequest request) {
        if (request.descripcionCultural() != null) {
            entidad.setDescripcionCultural(CatalogoTexto.limpiar(request.descripcionCultural()));
        }
        if (request.fuenteNombre() != null) {
            entidad.setFuenteNombre(CatalogoTexto.limpiar(request.fuenteNombre()));
        }
        if (request.fuenteUrl() != null) {
            entidad.setFuenteUrl(validarUrl(request.fuenteUrl()));
        }
        if (request.observaciones() != null) {
            entidad.setObservaciones(CatalogoTexto.limpiar(request.observaciones()));
        }
    }

    /** Evita duplicados aunque difieran en tildes o mayusculas ("Awa" vs "Awá"). */
    private void validarDuplicado(String nombre, Long idActual) {
        boolean duplicado = repository.findAll().stream()
                .filter(p -> idActual == null || !p.getId().equals(idActual))
                .anyMatch(p -> CatalogoTexto.mismoNombre(p.getNombre(), nombre));
        if (duplicado) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    idActual == null
                            ? "Ya existe un pueblo o comunidad con ese nombre."
                            : "Ya existe otro registro con ese nombre."
            );
        }
    }

    private PuebloComunidad obtenerEntidad(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pueblo o comunidad no encontrado."
                ));
    }

    private TipoPuebloComunidad parseTipo(String tipo) {
        try {
            return TipoPuebloComunidad.valueOf(tipo.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tipo no valido. Usa PUEBLO_INDIGENA, COMUNIDAD_LINGUISTICA u OTRA_COMUNIDAD_CULTURAL."
            );
        }
    }

    private String validarUrl(String valor) {
        String url = CatalogoTexto.limpiar(valor);
        if (url == null) {
            return null;
        }
        if (!(url.startsWith("https://") || url.startsWith("http://"))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fuente debe ser una URL HTTP o HTTPS valida."
            );
        }
        return url;
    }

    private String normalizar(String nombre) {
        return nombre == null ? "" : nombre.trim().replaceAll("\\s+", " ");
    }

    private void validarNombre(String nombre) {
        if (nombre.isBlank() || nombre.length() > 120) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre debe tener entre 1 y 120 caracteres."
            );
        }
    }

    private PuebloComunidadResponse toResponse(PuebloComunidad entidad) {
        TipoPuebloComunidad tipo = entidad.getTipo();
        return new PuebloComunidadResponse(
                entidad.getId(),
                entidad.getNombre(),
                tipo == null ? null : tipo.name(),
                tipo == null ? "Sin clasificar" : tipo.getDescripcion(),
                entidad.getDescripcionCultural(),
                entidad.getFuenteNombre(),
                entidad.getFuenteUrl(),
                entidad.getObservaciones()
        );
    }
}
