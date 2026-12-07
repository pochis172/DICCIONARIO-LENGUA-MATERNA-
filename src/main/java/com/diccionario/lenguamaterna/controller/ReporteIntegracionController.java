package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.service.ReportePdfService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ruta heredada de reportes PDF.
 *
 * La ruta oficial es GET /api/usuario/palabras/{id}/pdf (ReporteUsuarioController).
 * Ambas delegan en el mismo ReportePdfService y aplican la misma politica
 * (solo USUARIO; EDITOR, ADMINISTRADOR y SUPER_USUARIO reciben 403).
 * Se conserva por compatibilidad con clientes y pruebas existentes; el
 * frontend ya no la utiliza.
 */
@Deprecated(since = "2026-12")
@RestController
@RequestMapping("/api/admin/reportes")
public class ReporteIntegracionController {

    private final ReportePdfService reportePdfService;

    public ReporteIntegracionController(
            ReportePdfService reportePdfService
    ) {
        this.reportePdfService = reportePdfService;
    }

    @PreAuthorize("hasRole('USUARIO')")
    @GetMapping(
            value = "/palabras/{id}/pdf",
            produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<byte[]> generarReporte(
            @PathVariable Long id
    ) {

        byte[] pdf = reportePdfService.generar(id).contenido();

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=reporte-palabra-"
                                + id
                                + ".pdf"
                )
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
