package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.dto.DepartamentoDtos.DepartamentoRequest;
import com.diccionario.lenguamaterna.dto.DepartamentoDtos.DepartamentoResponse;
import com.diccionario.lenguamaterna.dto.DepartamentoDtos.RegionNaturalResponse;
import com.diccionario.lenguamaterna.service.DepartamentoService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class DepartamentoController {

    private final DepartamentoService departamentoService;

    public DepartamentoController(DepartamentoService departamentoService) {
        this.departamentoService = departamentoService;
    }

    // CONSULTA PUBLICA. Filtro opcional: ?regionId=
    @GetMapping("/diccionario/departamentos/catalogo")
    public List<DepartamentoResponse> listar(
        @RequestParam(required = false) Long regionId
    ) {
        return departamentoService.listar(regionId);
    }

    // CONSULTA PUBLICA: las seis regiones naturales de Colombia.
    @GetMapping("/diccionario/regiones-naturales")
    public List<RegionNaturalResponse> regionesNaturales() {
        return departamentoService.regionesNaturales();
    }

    @GetMapping("/diccionario/departamentos/catalogo/{id}")
    public DepartamentoResponse buscarPorId(@PathVariable Long id) {
        return departamentoService.buscarPorId(id);
    }

    @PostMapping("/admin/departamentos")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    public DepartamentoResponse crear(
        @Valid @RequestBody DepartamentoRequest request
    ) {
        return departamentoService.crear(request);
    }

    @PutMapping("/admin/departamentos/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    public DepartamentoResponse actualizar(
        @PathVariable Long id,
        @Valid @RequestBody DepartamentoRequest request
    ) {
        return departamentoService.actualizar(id, request);
    }
}
