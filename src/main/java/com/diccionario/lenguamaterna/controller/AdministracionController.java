package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion;
import com.diccionario.lenguamaterna.service.AuditoriaContexto;
import com.diccionario.lenguamaterna.dto.UsuarioCrudDtos.UsuarioResponse;
import com.diccionario.lenguamaterna.dto.EditorialDtos.HistorialEditorialResponse;
import com.diccionario.lenguamaterna.security.RolActual;
import com.diccionario.lenguamaterna.service.AdministracionService;
import com.diccionario.lenguamaterna.service.EditorialService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
public class AdministracionController {

    private final AdministracionService service;
    private final EditorialService editorialService;

    public AdministracionController(AdministracionService service, EditorialService editorialService) {
        this.service = service;
        this.editorialService = editorialService;
    }

    public record EstadoCuentaRequest(@NotNull Boolean activo) {
    }

    public record RolCuentaRequest(@NotBlank String rol) {
    }

    // ===================== PANEL (cualquier usuario autenticado) =====================

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/api/panel/resumen")
    public Map<String, Object> resumen(Authentication authentication) {
        return service.resumen(authentication.getName(), RolActual.de(authentication));
    }

    // ===================== CUENTAS (ADMINISTRADOR limitado) =====================

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    @GetMapping("/api/admin/cuentas")
    public List<UsuarioResponse> cuentas(Authentication authentication) {
        return service.listarCuentas(RolActual.de(authentication));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    @PatchMapping("/api/admin/cuentas/{id}/estado")
    public UsuarioResponse estadoCuenta(
            @PathVariable Long id,
            @Valid @RequestBody EstadoCuentaRequest request,
            Authentication authentication
    ) {
        AuditoriaContexto.describir(TipoAccion.CAMBIO_ESTADO_CUENTA,
                Boolean.TRUE.equals(request.activo()) ? "Activación de una cuenta" : "Desactivación de una cuenta");
        return service.cambiarEstadoCuenta(id, request.activo(), authentication.getName(), RolActual.de(authentication));
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    @PatchMapping("/api/admin/cuentas/{id}/rol")
    public UsuarioResponse rolCuenta(
            @PathVariable Long id,
            @Valid @RequestBody RolCuentaRequest request,
            Authentication authentication
    ) {
        AuditoriaContexto.describir(TipoAccion.CAMBIO_ROL, "Cambio de rol de una cuenta a " + nombreRol(request.rol()));
        return service.cambiarRolCuenta(id, request.rol(), authentication.getName(), RolActual.de(authentication));
    }

    /** Nombre de rol apto para la auditoria (solo letras y guion bajo). */
    static String nombreRol(String rol) {
        String limpio = rol == null ? "" : rol.trim().toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z_]", "");
        return limpio.isEmpty() ? "(sin indicar)" : limpio.substring(0, Math.min(limpio.length(), 30));
    }

    // La consulta de auditoria esta en AuditoriaController.

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    @GetMapping("/api/admin/actividad-reciente")
    public List<HistorialEditorialResponse> actividadReciente() {
        return editorialService.actividadReciente();
    }

    // ===================== SOLO SUPER_USUARIO =====================

    @PreAuthorize("hasRole('SUPER_USUARIO')")
    @GetMapping("/api/super/sistema")
    public Map<String, Object> sistema() {
        return service.sistema();
    }

    @PreAuthorize("hasRole('SUPER_USUARIO')")
    @GetMapping(value = "/api/super/respaldos/catalogo", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> respaldoCatalogo() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"respaldo-catalogo-" + LocalDate.now() + ".json\"")
                .body(service.exportarCatalogo());
    }
}
