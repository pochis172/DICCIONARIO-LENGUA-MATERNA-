package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.dto.RelacionTerritorialDtos.RelacionTerritorialRequest;
import com.diccionario.lenguamaterna.dto.RelacionTerritorialDtos.RelacionTerritorialResponse;
import com.diccionario.lenguamaterna.service.RelacionTerritorialService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class RelacionTerritorialController {

    private final RelacionTerritorialService service;

    public RelacionTerritorialController(RelacionTerritorialService service) {
        this.service = service;
    }

    @GetMapping("/diccionario/relaciones-territoriales")
    public List<RelacionTerritorialResponse> listar(
        @RequestParam(required = false) Long departamentoId,
        @RequestParam(required = false) Long puebloId,
        @RequestParam(required = false) Long lenguaId
    ) {
        return service.listar(departamentoId, puebloId, lenguaId);
    }

    @PostMapping("/admin/relaciones-territoriales")
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    public RelacionTerritorialResponse crear(
        @Valid @RequestBody RelacionTerritorialRequest request
    ) {
        return service.crear(request);
    }
}