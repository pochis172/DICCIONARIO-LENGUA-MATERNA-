package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.service.ReportePdfService;
import com.diccionario.lenguamaterna.service.ReportePdfService.PdfGenerado;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuario/palabras")
public class ReporteUsuarioController {

    private final ReportePdfService reportePdfService;

    public ReporteUsuarioController(ReportePdfService reportePdfService) {
        this.reportePdfService = reportePdfService;
    }

    @PreAuthorize("hasRole('USUARIO')")
    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> descargarFicha(@PathVariable Long id) {
        PdfGenerado pdf = reportePdfService.generar(id);
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + pdf.nombreArchivo() + "\""
                )
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf.contenido());
    }
}
