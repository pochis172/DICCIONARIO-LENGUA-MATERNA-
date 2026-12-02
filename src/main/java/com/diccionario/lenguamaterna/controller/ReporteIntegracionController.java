package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.dto.DictionaryDtos.PalabraResponse;
import com.diccionario.lenguamaterna.dto.ReporteMicroservicioRequest;
import com.diccionario.lenguamaterna.service.DictionaryService;
import com.diccionario.lenguamaterna.service.ReporteMicroservicioClient;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/reportes")
public class ReporteIntegracionController {

    private final DictionaryService dictionaryService;
    private final ReporteMicroservicioClient reporteMicroservicioClient;

    public ReporteIntegracionController(
            DictionaryService dictionaryService,
            ReporteMicroservicioClient reporteMicroservicioClient
    ) {
        this.dictionaryService = dictionaryService;
        this.reporteMicroservicioClient = reporteMicroservicioClient;
    }

    @PreAuthorize(
            "hasAnyRole('EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO')"
    )
    @GetMapping(
            value = "/palabras/{id}/pdf",
            produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<byte[]> generarReporte(
            @PathVariable Long id
    ) {

        PalabraResponse palabra =
                dictionaryService.obtener(
                        id,
                        null
                );

        String traduccion =
                palabra.traducciones() != null
                        && !palabra.traducciones().isEmpty()
                        ? palabra.traducciones()
                                .get(0)
                                .traduccion()
                        : "Sin traduccion registrada";

        ReporteMicroservicioRequest request =
                new ReporteMicroservicioRequest(
                        palabra.espanol(),
                        palabra.lengua().nombre(),
                        traduccion,
                        palabra.significado()
                );

        byte[] pdf =
                reporteMicroservicioClient
                        .generarPdf(request);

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
