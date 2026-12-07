package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.dto.PuebloComunidadDtos.PuebloComunidadRequest;
import com.diccionario.lenguamaterna.dto.PuebloComunidadDtos.PuebloComunidadResponse;
import com.diccionario.lenguamaterna.service.PuebloComunidadService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class PuebloComunidadController {

    private final PuebloComunidadService service;

    public PuebloComunidadController(PuebloComunidadService service) {
        this.service = service;
    }

    // CONSULTA PUBLICA
    @GetMapping("/api/diccionario/pueblos-comunidades/catalogo")
    public List<PuebloComunidadResponse> listar(
            @RequestParam(required = false) String tipo
    ) {
        return service.listar(tipo);
    }

    @GetMapping("/api/diccionario/pueblos-comunidades/catalogo/{id}")
    public PuebloComunidadResponse buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    // ADMINISTRACION: EDITOR, ADMINISTRADOR Y SUPER_USUARIO
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    @PostMapping("/api/admin/pueblos-comunidades")
    @ResponseStatus(HttpStatus.CREATED)
    public PuebloComunidadResponse crear(
            @Valid @RequestBody PuebloComunidadRequest request
    ) {
        return service.crear(request);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    @PutMapping("/api/admin/pueblos-comunidades/{id}")
    public PuebloComunidadResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PuebloComunidadRequest request
    ) {
        return service.actualizar(id, request);
    }
}