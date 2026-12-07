package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.dto.ReferenciaDtos.ReferenciaResponse;
import com.diccionario.lenguamaterna.service.ReferenciaService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/diccionario")
public class ReferenciaController {

    private final ReferenciaService referenciaService;

    public ReferenciaController(ReferenciaService referenciaService) {
        this.referenciaService = referenciaService;
    }

    // REFERENCIA EXTERNA DE UNA PALABRA (Wikipedia)
    // Requiere sesion (igual que el resto de /api/diccionario)
    @GetMapping("/palabras/{id}/referencia")
    public ReferenciaResponse referencia(@PathVariable Long id) {
        return referenciaService.obtener(id);
    }
}
