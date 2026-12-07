package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion;
import com.diccionario.lenguamaterna.service.AuditoriaContexto;
import com.diccionario.lenguamaterna.dto.EditorialDtos.EstadoEditorialResponse;
import com.diccionario.lenguamaterna.dto.EditorialDtos.HistorialEditorialResponse;
import com.diccionario.lenguamaterna.dto.EditorialDtos.RevisionRequest;
import com.diccionario.lenguamaterna.entity.PropuestaTerritorial;
import com.diccionario.lenguamaterna.repository.PropuestaTerritorialRepository;
import com.diccionario.lenguamaterna.security.RolActual;
import com.diccionario.lenguamaterna.service.CatalogoTexto;
import com.diccionario.lenguamaterna.service.EditorialService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Flujo editorial y propuestas territoriales.
 *
 * - EDITOR: consulta su contenido, envia a revision y propone cambios territoriales.
 * - ADMINISTRADOR: revisa (aprueba/rechaza) contenido y propuestas de otros.
 * - SUPER_USUARIO: supervisa y puede realizar ambas funciones.
 */
@RestController
@RequestMapping("/api/editorial")
public class EditorialController {

    private final EditorialService editorialService;
    private final PropuestaTerritorialRepository propuestaRepository;

    public EditorialController(
            EditorialService editorialService,
            PropuestaTerritorialRepository propuestaRepository
    ) {
        this.editorialService = editorialService;
        this.propuestaRepository = propuestaRepository;
    }

    // ===================== PALABRAS =====================

    @PreAuthorize("hasAnyRole('EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO')")
    @GetMapping("/palabras")
    public List<EstadoEditorialResponse> listar(
            @RequestParam(required = false) String estado,
            Authentication authentication
    ) {
        return editorialService.listar(estado, authentication.getName(), RolActual.de(authentication));
    }

    @PreAuthorize("hasAnyRole('EDITOR', 'SUPER_USUARIO')")
    @PostMapping("/palabras/{id}/enviar-revision")
    public EstadoEditorialResponse enviarARevision(@PathVariable Long id, Authentication authentication) {
        return editorialService.enviarARevision(id, authentication.getName(), RolActual.de(authentication));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    @PostMapping("/palabras/{id}/revision")
    public EstadoEditorialResponse revisar(
            @PathVariable Long id,
            @Valid @RequestBody RevisionRequest request,
            Authentication authentication
    ) {
        boolean aprobar = "APROBAR".equalsIgnoreCase(request.decision());
        AuditoriaContexto.describir(aprobar ? TipoAccion.APROBACION : TipoAccion.RECHAZO,
                aprobar ? "Aprobación y publicación de una palabra en revisión"
                        : "Rechazo con observaciones de una palabra en revisión");
        return editorialService.revisar(id, request, authentication.getName(), RolActual.de(authentication));
    }

    @PreAuthorize("hasAnyRole('EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO')")
    @GetMapping("/palabras/{id}/historial")
    public List<HistorialEditorialResponse> historial(@PathVariable Long id) {
        return editorialService.historial(id);
    }

    // ===================== PROPUESTAS TERRITORIALES =====================

    public record PropuestaRequest(
            @NotBlank
            @Pattern(regexp = "DEPARTAMENTO|PUEBLO|LENGUA|RELACION",
                    message = "El tipo debe ser DEPARTAMENTO, PUEBLO, LENGUA o RELACION")
            String tipo,
            @NotBlank @Size(max = 3000) String descripcion,
            @Size(max = 300) String fuenteNombre,
            @Size(max = 1000) String fuenteUrl
    ) {
    }

    public record PropuestaRevisionRequest(
            @NotBlank
            @Pattern(regexp = "APROBAR|RECHAZAR", message = "La decision debe ser APROBAR o RECHAZAR")
            String decision,
            @Size(max = 2000) String observaciones
    ) {
    }

    @PreAuthorize("hasAnyRole('EDITOR', 'SUPER_USUARIO')")
    @PostMapping("/propuestas-territoriales")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public PropuestaTerritorial proponer(
            @Valid @RequestBody PropuestaRequest request,
            Authentication authentication
    ) {
        String url = CatalogoTexto.limpiar(request.fuenteUrl());
        if (url != null && !(url.startsWith("https://") || url.startsWith("http://"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La fuente debe ser una URL HTTP o HTTPS valida.");
        }
        PropuestaTerritorial propuesta = new PropuestaTerritorial();
        propuesta.setTipo(request.tipo());
        propuesta.setDescripcion(request.descripcion().trim());
        propuesta.setFuenteNombre(CatalogoTexto.limpiar(request.fuenteNombre()));
        propuesta.setFuenteUrl(url);
        propuesta.setPropuestoPor(authentication.getName());
        return propuestaRepository.save(propuesta);
    }

    /** EDITOR ve sus propuestas; ADMINISTRADOR y SUPER_USUARIO ven todas. */
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO')")
    @GetMapping("/propuestas-territoriales")
    public List<PropuestaTerritorial> propuestas(Authentication authentication) {
        if (RolActual.es(authentication, RolActual.EDITOR)) {
            return propuestaRepository.findByPropuestoPorIgnoreCaseOrderByFechaPropuestaDesc(authentication.getName());
        }
        return propuestaRepository.findAllByOrderByFechaPropuestaDesc();
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    @PatchMapping("/propuestas-territoriales/{id}/revision")
    @Transactional
    public PropuestaTerritorial revisarPropuesta(
            @PathVariable Long id,
            @Valid @RequestBody PropuestaRevisionRequest request,
            Authentication authentication
    ) {
        boolean aprobarPropuesta = "APROBAR".equalsIgnoreCase(request.decision());
        AuditoriaContexto.describir(aprobarPropuesta ? TipoAccion.APROBACION : TipoAccion.RECHAZO,
                aprobarPropuesta ? "Aprobación de una propuesta territorial"
                        : "Rechazo con observaciones de una propuesta territorial");
        PropuestaTerritorial propuesta = propuestaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propuesta no encontrada."));
        if (!"PENDIENTE".equals(propuesta.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La propuesta ya fue revisada.");
        }
        if (authentication.getName().equalsIgnoreCase(propuesta.getPropuestoPor())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes revisar tu propia propuesta.");
        }
        String observaciones = CatalogoTexto.limpiar(request.observaciones());
        boolean aprobar = "APROBAR".equals(request.decision());
        if (!aprobar && observaciones == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Para rechazar debes indicar observaciones de revisión.");
        }
        propuesta.setEstado(aprobar ? "APROBADA" : "RECHAZADA");
        propuesta.setRevisadoPor(authentication.getName());
        propuesta.setFechaRevision(LocalDateTime.now());
        propuesta.setObservacionesRevision(observaciones);
        return propuestaRepository.save(propuesta);
    }
}
