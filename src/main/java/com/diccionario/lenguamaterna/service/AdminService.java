package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.DictionaryDtos.*;
import com.diccionario.lenguamaterna.dto.UserDtos.EstadoSugerenciaRequest;
import com.diccionario.lenguamaterna.dto.UserDtos.SugerenciaResponse;
import com.diccionario.lenguamaterna.entity.*;
import com.diccionario.lenguamaterna.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;


import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AdminService {

    private final PalabraRepository palabraRepository;
    private final LenguaRepository lenguaRepository;
    private final RegionRepository regionRepository;
    private final TraduccionRepository traduccionRepository;
    private final EjemploRepository ejemploRepository;
    private final AudioRepository audioRepository;
    private final FavoritoRepository favoritoRepository;
    private final HistorialRepository historialRepository;
    private final SugerenciaRepository sugerenciaRepository;
    private final AuditoriaSugerenciaRepository auditoriaSugerenciaRepository;
    private final UsuarioRepository usuarioRepository;
    private final DictionaryService dictionaryService;
    private final SuggestionService suggestionService;

    public AdminService(
            PalabraRepository palabraRepository,
            LenguaRepository lenguaRepository,
            RegionRepository regionRepository,
            TraduccionRepository traduccionRepository,
            EjemploRepository ejemploRepository,
            AudioRepository audioRepository,
            FavoritoRepository favoritoRepository,
            HistorialRepository historialRepository,
            SugerenciaRepository sugerenciaRepository,
            AuditoriaSugerenciaRepository auditoriaSugerenciaRepository,
            UsuarioRepository usuarioRepository,
            DictionaryService dictionaryService,
            SuggestionService suggestionService
    ) {
        this.palabraRepository = palabraRepository;
        this.lenguaRepository = lenguaRepository;
        this.regionRepository = regionRepository;
        this.traduccionRepository = traduccionRepository;
        this.ejemploRepository = ejemploRepository;
        this.audioRepository = audioRepository;
        this.favoritoRepository = favoritoRepository;
        this.historialRepository = historialRepository;
        this.sugerenciaRepository = sugerenciaRepository;
        this.auditoriaSugerenciaRepository = auditoriaSugerenciaRepository;
        this.usuarioRepository = usuarioRepository;
        this.dictionaryService = dictionaryService;
        this.suggestionService = suggestionService;
    }

    /*
     * LISTAR PALABRAS
     *
     * Si no se envía un término de búsqueda, devuelve todas
     * las palabras ordenadas alfabéticamente.
     *
     * Si se envía q, filtra por la palabra en español.
     */
    @Transactional(readOnly = true)
    public List<PalabraResponse> listarPalabras(String q) {

        List<Palabra> palabras;

        if (q == null || q.isBlank()) {
            palabras = palabraRepository.findAllByOrderByEspanolAsc();
        } else {
            palabras =
                    palabraRepository
                            .findByEspanolContainingIgnoreCaseOrderByEspanolAsc(
                                    q.trim()
                            );
        }

        return palabras.stream()
                .map(palabra -> dictionaryService.toResponse(palabra, null))
                .toList();
    }

    /*
     * CREAR PALABRA
     */
    @Transactional
    public PalabraResponse crear(PalabraRequest request) {

        validarRequest(request);

        String palabraNormalizada = request.espanol().trim();

        validarDuplicado(
                palabraNormalizada,
                request.lenguaId(),
                null
        );

        Palabra palabra = new Palabra();

        aplicarPalabra(palabra, request);

        Palabra guardada = palabraRepository.save(palabra);

        reemplazarDetalles(guardada, request);

        return dictionaryService.toResponse(guardada, null);
    }

    /*
     * EDITAR PALABRA
     */
    @Transactional
    public PalabraResponse editar(
            Long id,
            PalabraRequest request
    ) {

        validarRequest(request);

        Palabra palabra = palabraRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Palabra no encontrada."
                        )
                );

        String palabraNormalizada = request.espanol().trim();

        validarDuplicado(
                palabraNormalizada,
                request.lenguaId(),
                id
        );

        aplicarPalabra(palabra, request);

        Palabra actualizada = palabraRepository.save(palabra);

        reemplazarDetalles(actualizada, request);

        return dictionaryService.toResponse(actualizada, null);
    }

    /*
 * ACTUALIZAR DATOS DE UNA PALABRA
 *
 * Modifica solamente los campos enviados.
 * Conserva la lengua, las traducciones, los ejemplos y los audios.
 */
@Transactional
public PalabraResponse actualizarDatos(
        Long id,
        ActualizarPalabraRequest request
) {

    // Exigir al menos un campo con valor.
    if (request == null ||
            (request.espanol() == null &&
             request.categoria() == null &&
             request.significado() == null &&
             request.puebloComunidad() == null &&
             request.regionId() == null)) {

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Envía al menos un campo para actualizar."
        );
    }

    // Buscar la palabra que vamos a modificar.
    Palabra palabra = palabraRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Palabra no encontrada."
            ));

    // Validar todos los textos antes de modificar la palabra.
    String espanol = normalizarDatoParcial(
            request.espanol(),
            "espanol"
    );

    String categoria = normalizarDatoParcial(
            request.categoria(),
            "categoria"
    );

    String significado = normalizarDatoParcial(
            request.significado(),
            "significado"
    );
    String puebloComunidad = normalizarDatoParcial(
            request.puebloComunidad(),
            "puebloComunidad"
    );

    // Cambiar únicamente los campos que tienen un valor.
    if (espanol != null) {

        validarDuplicado(
                espanol,
                palabra.getLengua().getId(),
                id
        );

        palabra.setEspanol(espanol);
    }

    if (categoria != null) {
        palabra.setCategoria(categoria);
    }

    if (significado != null) {
        palabra.setSignificado(significado);
    }

    if (puebloComunidad != null) {
        palabra.setPuebloComunidad(puebloComunidad);
    }

    if (request.regionId() != null) {
        palabra.setRegion(regionRepository.findById(request.regionId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Región no válida."
                )));
    }

    Palabra actualizada = palabraRepository.save(palabra);

    return dictionaryService.toResponse(actualizada, null);
}

/*
 * VALIDAR Y LIMPIAR UN CAMPO OPCIONAL
 */
private String normalizarDatoParcial(
        String valor,
        String campo
) {

    // null significa que este campo no se modifica.
    if (valor == null) {
        return null;
    }

    // Rechazar textos vacíos o compuestos solamente por espacios.
    if (valor.isBlank()) {

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El campo " + campo + " no puede estar vacío."
        );
    }

    // Quitar espacios al inicio y al final.
    return valor.trim();
}

    /*
     * ELIMINAR PALABRA
     */
    @Transactional
    public void eliminar(Long id) {

        if (!palabraRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Palabra no encontrada."
            );
        }

        /*
         * Se eliminan primero los registros relacionados
         * para conservar la integridad referencial.
         */
        historialRepository.deleteByPalabraId(id);
        favoritoRepository.deleteByPalabraId(id);
        traduccionRepository.deleteByPalabraId(id);
        ejemploRepository.deleteByPalabraId(id);
        audioRepository.deleteByPalabraId(id);

        palabraRepository.deleteById(id);
    }

    /*
     * SUGERENCIAS
     */
    @Transactional(readOnly = true)
    public List<SugerenciaResponse> sugerencias() {

        return sugerenciaRepository
                .findAllByOrderByFechaCreacionDesc()
                .stream()
                .map(suggestionService::toResponse)
                .toList();
    }

    @Transactional
    public SugerenciaResponse cambiarEstadoSugerencia(
            Long id,
            EstadoSugerenciaRequest request,
            String correoRevisor
    ) {

        String normalizado =
                request.estado() == null
                        ? ""
                        : request.estado().trim().toUpperCase(Locale.ROOT);

        if (!List.of(
                "APROBADA",
                "RECHAZADA"
        ).contains(normalizado)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La moderación solo permite aprobar o rechazar."
            );
        }

        Usuario revisor = usuarioRepository
                .findByCorreoIgnoreCase(correoRevisor)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "No se pudo identificar al moderador."
                ));

        Sugerencia sugerencia =
                sugerenciaRepository.findByIdForUpdate(id)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Sugerencia no encontrada."
                                )
                        );

        if (!"PENDIENTE".equalsIgnoreCase(sugerencia.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Solo se pueden moderar sugerencias pendientes."
            );
        }

        if ("APROBADA".equals(normalizado)) {
            if (sugerencia.getUsuario().getId().equals(revisor.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No puedes aprobar tu propia sugerencia."
                );
            }

            aprobarSugerencia(sugerencia, request);
            sugerencia.setMotivoRechazo(null);
        } else {
            if (request.motivoRechazo() == null || request.motivoRechazo().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Debes indicar el motivo del rechazo."
                );
            }
            sugerencia.setMotivoRechazo(request.motivoRechazo().trim());
        }

        String estadoAnterior = sugerencia.getEstado();
        sugerencia.setEstado(normalizado);
        sugerencia.setRevisor(revisor);
        sugerencia.setFechaRevision(java.time.LocalDateTime.now());

        Sugerencia guardada =
                sugerenciaRepository.save(sugerencia);

        AuditoriaSugerencia auditoria = new AuditoriaSugerencia();
        auditoria.setSugerencia(guardada);
        auditoria.setRevisor(revisor);
        auditoria.setEstadoAnterior(estadoAnterior);
        auditoria.setEstadoNuevo(normalizado);
        auditoria.setMotivoRechazo(guardada.getMotivoRechazo());
        auditoriaSugerenciaRepository.save(auditoria);

        return suggestionService.toResponse(guardada);
    }

    private void aprobarSugerencia(
            Sugerencia sugerencia,
            EstadoSugerenciaRequest request
    ) {
        String espanol = valor(request.palabraSugerida(), sugerencia.getPalabraSugerida());
        String traduccionTexto = valor(request.posibleTraduccion(), sugerencia.getPosibleTraduccion());
        Long lenguaId = request.lenguaId() == null
                ? (sugerencia.getLengua() == null ? null : sugerencia.getLengua().getId())
                : request.lenguaId();
        String significado = valor(request.significado(),
                sugerencia.getSignificado() == null ? sugerencia.getDescripcion() : sugerencia.getSignificado());
        String categoria = valor(request.categoria(), sugerencia.getCategoria());
        String ejemplo = valor(request.ejemplo(), sugerencia.getEjemplo());

        if (espanol == null || traduccionTexto == null || lenguaId == null
                || significado == null || categoria == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Completa palabra, traducción, lengua, significado y categoría antes de aprobar."
            );
        }

        validarDuplicado(espanol, lenguaId, null);
        Lengua lengua = lenguaRepository.findById(lenguaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Lengua no válida."
                ));

        Palabra palabra = new Palabra();
        palabra.setEspanol(espanol);
        palabra.setCategoria(categoria);
        palabra.setSignificado(significado);
        palabra.setLengua(lengua);
        String puebloComunidad = valor(request.puebloComunidad(), null);
        palabra.setPuebloComunidad(puebloComunidad);
        if (request.regionId() != null) {
            palabra.setRegion(regionRepository.findById(request.regionId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Región no válida."
                    )));
        }
        Palabra guardada = palabraRepository.save(palabra);

        Traduccion traduccion = new Traduccion();
        traduccion.setPalabra(guardada);
        traduccion.setLengua(lengua);
        traduccion.setTraduccion(traduccionTexto);
        traduccionRepository.save(traduccion);

        if (ejemplo != null) {
            Ejemplo nuevoEjemplo = new Ejemplo();
            nuevoEjemplo.setPalabra(guardada);
            nuevoEjemplo.setEjemplo(ejemplo);
            ejemploRepository.save(nuevoEjemplo);
        }

        sugerencia.setPalabraSugerida(espanol);
        sugerencia.setPosibleTraduccion(traduccionTexto);
        sugerencia.setLengua(lengua);
        sugerencia.setSignificado(significado);
        sugerencia.setCategoria(categoria);
        sugerencia.setEjemplo(ejemplo);
    }

    private String valor(String candidato, String existente) {
        String valor = candidato == null ? existente : candidato;
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    /*
     * VALIDACIÓN GENERAL DEL REQUEST
     */
    private void validarRequest(PalabraRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos de la palabra son obligatorios."
            );
        }

        if (request.espanol() == null ||
                request.espanol().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La palabra en español es obligatoria."
            );
        }

        if (request.categoria() == null ||
                request.categoria().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La categoría es obligatoria."
            );
        }

        if (request.significado() == null ||
                request.significado().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El significado es obligatorio."
            );
        }

        if (request.lenguaId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La lengua es obligatoria."
            );
        }
    }

    /*
     * VALIDACIÓN DE DUPLICADOS
     *
     * No permite registrar dos veces la misma palabra
     * dentro de la misma lengua.
     */
    private void validarDuplicado(
            String espanol,
            Long lenguaId,
            Long idActual
    ) {

        boolean existe;

        if (idActual == null) {

            existe =
                    palabraRepository
                            .existsByEspanolIgnoreCaseAndLengua_Id(
                                    espanol,
                                    lenguaId
                            );

        } else {

            existe =
                    palabraRepository
                            .existsByEspanolIgnoreCaseAndLengua_IdAndIdNot(
                                    espanol,
                                    lenguaId,
                                    idActual
                            );
        }

        if (existe) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe esta palabra registrada para la lengua seleccionada."
            );
        }
    }

    /*
     * ASIGNAR DATOS PRINCIPALES DE PALABRA
     */
    private void aplicarPalabra(
            Palabra palabra,
            PalabraRequest request
    ) {

        Lengua lengua =
                lenguaRepository
                        .findById(request.lenguaId())
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Lengua no válida."
                                )
                        );

        palabra.setEspanol(
                request.espanol().trim()
        );

        palabra.setCategoria(
                request.categoria().trim()
        );

        palabra.setSignificado(
                request.significado().trim()
        );

        palabra.setLengua(lengua);
        palabra.setPuebloComunidad(
                request.puebloComunidad() == null || request.puebloComunidad().isBlank()
                        ? null
                        : request.puebloComunidad().trim()
        );
        palabra.setRegion(request.regionId() == null
                ? null
                : regionRepository.findById(request.regionId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Región no válida."
                        )));
    }

    /*
     * TRADUCCIONES, EJEMPLOS Y AUDIOS
     */
    private void reemplazarDetalles(
            Palabra palabra,
            PalabraRequest request
    ) {
        Set<String> audiosExistentes = palabra.getId() == null
                ? Set.of()
                : audioRepository.findByPalabraIdOrderByIdAsc(palabra.getId()).stream()
                        .map(Audio::getUrlAudio)
                        .collect(java.util.stream.Collectors.toSet());

        traduccionRepository.deleteByPalabraId(
                palabra.getId()
        );

        ejemploRepository.deleteByPalabraId(
                palabra.getId()
        );

        audioRepository.deleteByPalabraId(
                palabra.getId()
        );

        /*
         * TRADUCCIONES
         */
        if (request.traducciones() != null) {

            for (TraduccionInput input :
                    request.traducciones()) {

                if (input == null ||
                        input.traduccion() == null ||
                        input.traduccion().isBlank()) {
                    continue;
                }

                Lengua lengua;

                if (input.lenguaId() == null) {

                    lengua = palabra.getLengua();

                } else {

                    lengua =
                            lenguaRepository
                                    .findById(input.lenguaId())
                                    .orElseThrow(() ->
                                            new ResponseStatusException(
                                                    HttpStatus.BAD_REQUEST,
                                                    "Lengua de traducción no válida."
                                            )
                                    );
                }

                Traduccion traduccion =
                        new Traduccion();

                traduccion.setPalabra(palabra);
                traduccion.setLengua(lengua);

                traduccion.setTraduccion(
                        input.traduccion().trim()
                );

                traduccionRepository.save(
                        traduccion
                );
            }
        }

        /*
         * EJEMPLOS
         */
        if (request.ejemplos() != null) {

            for (String texto :
                    request.ejemplos()) {

                if (texto == null ||
                        texto.isBlank()) {
                    continue;
                }

                Ejemplo ejemplo =
                        new Ejemplo();

                ejemplo.setPalabra(palabra);

                ejemplo.setEjemplo(
                        texto.trim()
                );

                ejemploRepository.save(
                        ejemplo
                );
            }
        }

        /*
         * AUDIOS
         */
        if (request.audios() != null) {

            for (AudioInput input :
                    request.audios()) {

                if (input == null ||
                        input.urlAudio() == null ||
                        input.urlAudio().isBlank()) {
                    continue;
                }

                String urlAudio = input.urlAudio().trim();
                if (!audiosExistentes.contains(urlAudio)
                        && !urlAudio.matches(
                                "^/uploads/audio/[0-9a-fA-F-]{36}\\.(?i:mp3|wav|ogg|m4a)$"
                        )) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "El audio debe cargarse desde el formulario; no uses rutas o URLs arbitrarias."
                    );
                }

                Audio audio =
                        new Audio();

                audio.setPalabra(palabra);

                audio.setUrlAudio(
                        urlAudio
                );

                if (input.tipo() != null) {
                    audio.setTipo(
                            input.tipo().trim()
                    );
                }

                audioRepository.save(audio);
            }
        }
    }
}