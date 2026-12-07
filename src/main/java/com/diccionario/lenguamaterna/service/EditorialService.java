package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.EditorialDtos.EstadoEditorialResponse;
import com.diccionario.lenguamaterna.dto.EditorialDtos.HistorialEditorialResponse;
import com.diccionario.lenguamaterna.dto.EditorialDtos.RevisionRequest;
import com.diccionario.lenguamaterna.entity.EstadoEditorial;
import com.diccionario.lenguamaterna.entity.HistorialEditorialPalabra;
import com.diccionario.lenguamaterna.entity.Palabra;
import com.diccionario.lenguamaterna.repository.HistorialEditorialPalabraRepository;
import com.diccionario.lenguamaterna.repository.PalabraRepository;
import com.diccionario.lenguamaterna.security.RolActual;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Flujo editorial de palabras:
 *
 * 1. EDITOR crea o modifica  -> BORRADOR (no visible para USUARIO).
 * 2. EDITOR envia a revision -> EN_REVISION.
 * 3. ADMINISTRADOR o SUPER_USUARIO aprueba (PUBLICADA) o rechaza (RECHAZADA,
 *    con observaciones obligatorias).
 *
 * Nadie puede aprobar contenido que creo o modifico por ultima vez.
 * ADMINISTRADOR y SUPER_USUARIO publican directamente lo que crean, porque
 * tienen permiso de aprobacion; queda registrado en el historial.
 */
@Service
public class EditorialService {

    private final PalabraRepository palabraRepository;
    private final HistorialEditorialPalabraRepository historialRepository;

    public EditorialService(
        PalabraRepository palabraRepository,
        HistorialEditorialPalabraRepository historialRepository
    ) {
        this.palabraRepository = palabraRepository;
        this.historialRepository = historialRepository;
    }

    @Transactional
    public void registrarCreacion(Long palabraId, String correo, String rol) {
        Palabra palabra = obtener(palabraId);
        LocalDateTime ahora = LocalDateTime.now();
        palabra.setCreadoPor(correo);
        palabra.setFechaCreacion(ahora);
        palabra.setModificadoPor(correo);
        palabra.setFechaModificacion(ahora);

        if (RolActual.EDITOR.equals(rol)) {
            palabra.setEstadoEditorial(EstadoEditorial.BORRADOR);
            registrar(palabra, "CREACION", null, EstadoEditorial.BORRADOR, correo, rol, null);
        } else {
            palabra.setEstadoEditorial(EstadoEditorial.PUBLICADA);
            palabra.setRevisadoPor(correo);
            palabra.setFechaRevision(ahora);
            palabra.setObservacionesRevision("Publicación directa por un rol con permiso de aprobación (" + rol + ").");
            registrar(palabra, "CREACION_Y_PUBLICACION", null, EstadoEditorial.PUBLICADA, correo, rol,
                palabra.getObservacionesRevision());
        }
        palabraRepository.save(palabra);
    }

    @Transactional
    public void registrarModificacion(Long palabraId, String correo, String rol) {
        Palabra palabra = obtener(palabraId);
        EstadoEditorial anterior = estado(palabra);
        palabra.setModificadoPor(correo);
        palabra.setFechaModificacion(LocalDateTime.now());

        EstadoEditorial nuevo = anterior;
        if (RolActual.EDITOR.equals(rol)) {
            // Un cambio del editor siempre vuelve a requerir revision.
            nuevo = EstadoEditorial.BORRADOR;
        }
        palabra.setEstadoEditorial(nuevo);
        registrar(palabra, "MODIFICACION", anterior, nuevo, correo, rol, null);
        palabraRepository.save(palabra);
    }

    @Transactional
    public EstadoEditorialResponse enviarARevision(Long palabraId, String correo, String rol) {
        Palabra palabra = obtener(palabraId);
        EstadoEditorial anterior = estado(palabra);

        if (anterior != EstadoEditorial.BORRADOR && anterior != EstadoEditorial.RECHAZADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Solo se pueden enviar a revisión borradores o contenido rechazado.");
        }
        if (RolActual.EDITOR.equals(rol) && !participo(palabra, correo)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Solo puedes enviar a revisión el contenido que creaste o modificaste.");
        }

        palabra.setEstadoEditorial(EstadoEditorial.EN_REVISION);
        registrar(palabra, "ENVIO_A_REVISION", anterior, EstadoEditorial.EN_REVISION, correo, rol, null);
        return toResponse(palabraRepository.save(palabra));
    }

    @Transactional
    public EstadoEditorialResponse revisar(Long palabraId, RevisionRequest request, String correo, String rol) {
        Palabra palabra = obtener(palabraId);
        EstadoEditorial anterior = estado(palabra);

        if (anterior != EstadoEditorial.EN_REVISION) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Solo se puede revisar contenido que está en revisión.");
        }
        if (participo(palabra, correo) || participoSegunHistorial(palabraId, correo)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "No puedes aprobar ni rechazar contenido que creaste o modificaste.");
        }

        String observaciones = CatalogoTexto.limpiar(request.observaciones());
        boolean aprobar = "APROBAR".equals(request.decision().toUpperCase(Locale.ROOT));
        if (!aprobar && observaciones == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Para rechazar debes indicar observaciones de revisión.");
        }

        EstadoEditorial nuevo = aprobar ? EstadoEditorial.PUBLICADA : EstadoEditorial.RECHAZADA;
        palabra.setEstadoEditorial(nuevo);
        palabra.setRevisadoPor(correo);
        palabra.setFechaRevision(LocalDateTime.now());
        palabra.setObservacionesRevision(observaciones);
        registrar(palabra, aprobar ? "APROBACION" : "RECHAZO", anterior, nuevo, correo, rol, observaciones);
        return toResponse(palabraRepository.save(palabra));
    }

    /**
     * EDITOR: solo el contenido en el que participo.
     * ADMINISTRADOR y SUPER_USUARIO: todo.
     */
    @Transactional(readOnly = true)
    public List<EstadoEditorialResponse> listar(String estado, String correo, String rol) {
        EstadoEditorial filtro = parseEstado(estado);
        return palabraRepository.findAll().stream()
            .filter(p -> filtro == null || estado(p) == filtro)
            .filter(p -> !RolActual.EDITOR.equals(rol) || participo(p, correo))
            .sorted(Comparator.comparing(
                (Palabra p) -> p.getFechaModificacion() == null ? LocalDateTime.MIN : p.getFechaModificacion())
                .reversed())
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<HistorialEditorialResponse> historial(Long palabraId) {
        return historialRepository.findByPalabraIdOrderByFechaAscIdAsc(palabraId).stream()
            .map(this::toHistorial)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<HistorialEditorialResponse> actividadReciente() {
        return historialRepository.findTop20ByOrderByFechaDescIdDesc().stream()
            .map(this::toHistorial)
            .toList();
    }

    @Transactional(readOnly = true)
    public long contar(EstadoEditorial estado, String correo) {
        return palabraRepository.findAll().stream()
            .filter(p -> estado(p) == estado)
            .filter(p -> correo == null || participo(p, correo))
            .count();
    }

    // -----------------------------------------------------------------

    private EstadoEditorial estado(Palabra palabra) {
        return palabra.getEstadoEditorial() == null ? EstadoEditorial.PUBLICADA : palabra.getEstadoEditorial();
    }

    private boolean participo(Palabra palabra, String correo) {
        return correo != null
            && (correo.equalsIgnoreCase(palabra.getCreadoPor())
                || correo.equalsIgnoreCase(palabra.getModificadoPor()));
    }

    /** Revisa todo el historial: quien creo o modifico en algun momento no puede revisar. */
    private boolean participoSegunHistorial(Long palabraId, String correo) {
        return historialRepository.findByPalabraIdOrderByFechaAscIdAsc(palabraId).stream()
            .filter(h -> "CREACION".equals(h.getAccion()) || "MODIFICACION".equals(h.getAccion()))
            .anyMatch(h -> correo.equalsIgnoreCase(h.getUsuarioCorreo()));
    }

    private EstadoEditorial parseEstado(String estado) {
        if (estado == null || estado.isBlank()) {
            return null;
        }
        try {
            return EstadoEditorial.valueOf(estado.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Estado no válido. Usa BORRADOR, EN_REVISION, PUBLICADA o RECHAZADA.");
        }
    }

    private Palabra obtener(Long id) {
        return palabraRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Palabra no encontrada."));
    }

    private void registrar(
        Palabra palabra, String accion, EstadoEditorial anterior, EstadoEditorial nuevo,
        String correo, String rol, String observaciones
    ) {
        HistorialEditorialPalabra h = new HistorialEditorialPalabra();
        h.setPalabraId(palabra.getId());
        h.setPalabraEspanol(palabra.getEspanol());
        h.setAccion(accion);
        h.setEstadoAnterior(anterior == null ? null : anterior.name());
        h.setEstadoNuevo(nuevo == null ? null : nuevo.name());
        h.setUsuarioCorreo(correo);
        h.setUsuarioRol(rol);
        h.setObservaciones(observaciones);
        historialRepository.save(h);
    }

    private EstadoEditorialResponse toResponse(Palabra p) {
        return new EstadoEditorialResponse(
            p.getId(), p.getEspanol(),
            p.getLengua() == null ? null : p.getLengua().getNombre(),
            p.getCategoria(), estado(p).name(),
            p.getCreadoPor(), p.getFechaCreacion(),
            p.getModificadoPor(), p.getFechaModificacion(),
            p.getRevisadoPor(), p.getFechaRevision(), p.getObservacionesRevision()
        );
    }

    private HistorialEditorialResponse toHistorial(HistorialEditorialPalabra h) {
        return new HistorialEditorialResponse(
            h.getId(), h.getPalabraId(), h.getPalabraEspanol(), h.getAccion(),
            h.getEstadoAnterior(), h.getEstadoNuevo(), h.getUsuarioCorreo(),
            h.getUsuarioRol(), h.getObservaciones(), h.getFecha()
        );
    }
}
