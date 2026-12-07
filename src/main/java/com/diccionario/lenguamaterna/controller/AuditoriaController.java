package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.dto.AuditoriaDtos.FiltroAuditoria;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.OpcionesAuditoriaResponse;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.PaginaAuditoriaResponse;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.RegistroAuditoriaResponse;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.RegistroManualRequest;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.ResumenAuditoriaResponse;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Modulo;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Origen;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Resultado;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion;
import com.diccionario.lenguamaterna.security.RolActual;
import com.diccionario.lenguamaterna.service.AuditoriaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * Modulo "Auditoria y registros" (ADMINISTRADOR y SUPER_USUARIO).
 *
 * Solo consulta y alta de registros manuales: no existen rutas para editar
 * ni eliminar registros (PUT, PATCH y DELETE responden 405).
 */
@RestController
@RequestMapping("/api/admin/auditoria")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    public AuditoriaController(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @GetMapping
    public PaginaAuditoriaResponse consultar(
            @RequestParam(required = false) String usuario,
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) TipoAccion tipo,
            @RequestParam(required = false) Modulo modulo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Resultado resultado,
            @RequestParam(required = false) Origen origen,
            @RequestParam(required = false) Integer pagina,
            @RequestParam(required = false) Integer tamano,
            Authentication authentication
    ) {
        return auditoriaService.consultar(
                new FiltroAuditoria(usuario, texto, tipo, modulo, desde, hasta, resultado, origen),
                pagina, tamano, RolActual.de(authentication));
    }

    @GetMapping("/resumen")
    public ResumenAuditoriaResponse resumen(Authentication authentication) {
        return auditoriaService.resumen(RolActual.de(authentication));
    }

    @GetMapping("/opciones")
    public OpcionesAuditoriaResponse opciones(Authentication authentication) {
        return auditoriaService.opciones(RolActual.de(authentication));
    }

    @GetMapping("/{id}")
    public RegistroAuditoriaResponse detalle(@PathVariable Long id, Authentication authentication) {
        return auditoriaService.detalle(id, RolActual.de(authentication));
    }

    @PostMapping("/manuales")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroAuditoriaResponse crearManual(
            @Valid @RequestBody RegistroManualRequest request,
            Authentication authentication
    ) {
        return auditoriaService.crearManual(request, authentication.getName(), RolActual.de(authentication));
    }
}
