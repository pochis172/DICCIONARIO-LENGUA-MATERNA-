package com.diccionario.reportes.controller;

import com.diccionario.reportes.dto.ReporteRequest;
import com.diccionario.reportes.service.ReporteService;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(
            ReporteService reporteService
    ) {
        this.reporteService = reporteService;
    }

    // COMPROBAR QUE EL MICROSERVICIO ESTA ACTIVO
    @GetMapping("/health")
    public Map<String, String> health() {

        return Map.of(
                "servicio", "microservicio-reportes",
                "estado", "OK",
                "puerto", "8081"
        );
    }

    // GENERAR REPORTE PDF
    @PostMapping(
            value = "/pdf",
            produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<byte[]> generarPdf(
            @Valid
            @RequestBody
            ReporteRequest request
    ) {

        byte[] pdf =
                reporteService.generarPdf(request);

        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=reporte-palabra.pdf"
                )
                .contentType(
                        MediaType.APPLICATION_PDF
                )
                .body(pdf);
    }
}