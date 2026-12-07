package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.CatalogoImagenResponse;
import com.diccionario.lenguamaterna.dto.DictionaryDtos.PalabraResponse;
import com.diccionario.lenguamaterna.dto.FichaPalabraDtos.DocumentacionPalabraRequest;
import com.diccionario.lenguamaterna.dto.FichaPalabraDtos.FichaPalabraResponse;
import com.diccionario.lenguamaterna.dto.PuebloComunidadDtos.PuebloComunidadResponse;
import com.diccionario.lenguamaterna.dto.RelacionTerritorialDtos.RelacionTerritorialResponse;
import com.diccionario.lenguamaterna.entity.Palabra;
import com.diccionario.lenguamaterna.entity.PuebloComunidad;
import com.diccionario.lenguamaterna.entity.Region;
import com.diccionario.lenguamaterna.repository.DepartamentoRepository;
import com.diccionario.lenguamaterna.repository.PalabraRepository;
import com.diccionario.lenguamaterna.repository.PuebloComunidadRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Construye la ficha completa de una palabra a partir de datos reales:
 * palabra, lengua, pueblo, relaciones territoriales (departamento y region),
 * imagen publicada del pueblo, informacion cultural y fuente documental.
 */
@Service
public class FichaPalabraService {

    private final PalabraRepository palabraRepository;
    private final PuebloComunidadRepository puebloRepository;
    private final DepartamentoRepository departamentoRepository;
    private final DictionaryService dictionaryService;
    private final RelacionTerritorialService relacionService;
    private final PuebloComunidadService puebloService;
    private final CatalogoImagenService imagenService;

    public FichaPalabraService(
        PalabraRepository palabraRepository,
        PuebloComunidadRepository puebloRepository,
        DepartamentoRepository departamentoRepository,
        DictionaryService dictionaryService,
        RelacionTerritorialService relacionService,
        PuebloComunidadService puebloService,
        CatalogoImagenService imagenService
    ) {
        this.palabraRepository = palabraRepository;
        this.puebloRepository = puebloRepository;
        this.departamentoRepository = departamentoRepository;
        this.dictionaryService = dictionaryService;
        this.relacionService = relacionService;
        this.puebloService = puebloService;
        this.imagenService = imagenService;
    }

    @Transactional(readOnly = true)
    public FichaPalabraResponse ficha(Long palabraId, Long usuarioId) {
        return ficha(palabraId, usuarioId, false);
    }

    @Transactional(readOnly = true)
    public FichaPalabraResponse ficha(Long palabraId, Long usuarioId, boolean incluirNoPublicadas) {
        Palabra palabra = obtener(palabraId);
        if (!incluirNoPublicadas && !palabra.estaPublicada()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Palabra no encontrada.");
        }
        PalabraResponse base = dictionaryService.toResponse(palabra, usuarioId);

        Optional<PuebloComunidad> pueblo = Optional.ofNullable(palabra.getPuebloComunidad())
            .flatMap(nombre -> puebloRepository.findAll().stream()
                .filter(p -> CatalogoTexto.mismoNombre(p.getNombre(), nombre))
                .findFirst());

        Long lenguaId = palabra.getLengua().getId();
        List<RelacionTerritorialResponse> relaciones = pueblo
            .map(p -> relacionService.listar(null, p.getId(), lenguaId))
            .filter(lista -> !lista.isEmpty())
            .orElseGet(() -> relacionService.listar(null, null, lenguaId));

        List<String> departamentos = relaciones.stream()
            .map(RelacionTerritorialResponse::departamento)
            .distinct()
            .toList();

        Set<String> regiones = new LinkedHashSet<>();
        relaciones.stream()
            .map(RelacionTerritorialResponse::departamentoId)
            .distinct()
            .forEach(id -> departamentoRepository.findById(id).ifPresent(d ->
                d.getRegiones().stream()
                    .filter(r -> r.getCodigo() != null)
                    .map(Region::getNombre)
                    .sorted()
                    .forEach(regiones::add)));
        if (regiones.isEmpty() && palabra.getRegion() != null) {
            regiones.add(palabra.getRegion().getNombre());
        }

        PuebloComunidadResponse puebloResponse = pueblo
            .map(p -> puebloService.buscarPorId(p.getId()))
            .orElse(null);
        CatalogoImagenResponse imagen = pueblo
            .flatMap(p -> imagenService.buscar("PUEBLO", p.getId()))
            .orElse(null);

        return new FichaPalabraResponse(
            base,
            palabra.getInformacionCultural(),
            palabra.getFuenteNombre(),
            palabra.getFuenteUrl(),
            puebloResponse,
            departamentos,
            List.copyOf(regiones),
            relaciones,
            imagen
        );
    }

    @Transactional
    public FichaPalabraResponse documentar(Long palabraId, DocumentacionPalabraRequest request) {
        Palabra palabra = obtener(palabraId);
        String url = CatalogoTexto.limpiar(request.fuenteUrl());
        if (url != null && !(url.startsWith("https://") || url.startsWith("http://"))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "La fuente debe ser una URL HTTP o HTTPS valida.");
        }
        String informacion = CatalogoTexto.limpiar(request.informacionCultural());
        String fuente = CatalogoTexto.limpiar(request.fuenteNombre());
        if (informacion != null && fuente == null && url == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La información cultural debe acompañarse de su fuente documental.");
        }
        palabra.setInformacionCultural(informacion);
        palabra.setFuenteNombre(fuente);
        palabra.setFuenteUrl(url);
        palabraRepository.save(palabra);
        return ficha(palabraId, null, true);
    }

    private Palabra obtener(Long id) {
        return palabraRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Palabra no encontrada."));
    }
}
