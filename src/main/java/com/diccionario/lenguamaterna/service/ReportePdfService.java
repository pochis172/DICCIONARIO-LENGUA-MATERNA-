package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.DictionaryDtos.PalabraResponse;
import com.diccionario.lenguamaterna.dto.ReporteMicroservicioRequest;
import com.diccionario.lenguamaterna.dto.ReporteMicroservicioRequest.Traduccion;

import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
public class ReportePdfService {

    private final DictionaryService dictionaryService;
    private final ReporteMicroservicioClient reporteMicroservicioClient;

    public ReportePdfService(
            DictionaryService dictionaryService,
            ReporteMicroservicioClient reporteMicroservicioClient
    ) {
        this.dictionaryService = dictionaryService;
        this.reporteMicroservicioClient = reporteMicroservicioClient;
    }

    public PdfGenerado generar(Long id) {
        PalabraResponse palabra = dictionaryService.obtener(id, null);
        List<Traduccion> traducciones = palabra.traducciones() == null
                ? List.of()
                : palabra.traducciones().stream()
                        .map(traduccion -> new Traduccion(
                                traduccion.lengua(),
                                traduccion.traduccion()
                        ))
                        .toList();

        ReporteMicroservicioRequest request = new ReporteMicroservicioRequest(
                palabra.espanol(),
                palabra.categoria(),
                palabra.significado(),
                palabra.lengua() == null ? null : palabra.lengua().nombre(),
                palabra.lengua() == null ? null : palabra.lengua().familiaLinguistica(),
                palabra.lengua() == null ? null : palabra.lengua().region(),
                palabra.puebloComunidad(),
                palabra.region(),
                traducciones,
                palabra.ejemplos() == null ? List.of() : palabra.ejemplos()
        );

        return new PdfGenerado(
                reporteMicroservicioClient.generarPdf(request),
                nombreArchivo(palabra)
        );
    }

    private String nombreArchivo(PalabraResponse palabra) {
        String palabraIndigena = palabra.traducciones() == null
                ? null
                : palabra.traducciones().stream()
                        .filter(traduccion -> palabra.lengua() != null
                                && palabra.lengua().nombre().equals(traduccion.lengua()))
                        .map(traduccion -> traduccion.traduccion())
                        .filter(traduccion -> traduccion != null && !traduccion.isBlank())
                        .findFirst()
                        .orElse(null);
        String nombre = palabraIndigena == null || palabraIndigena.isBlank()
                ? palabra.espanol()
                : palabraIndigena;
        String slug = Normalizer.normalize(nombre, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");

        return "ficha-" + (slug.isBlank() ? "palabra-" + palabra.id() : slug) + ".pdf";
    }

    public record PdfGenerado(byte[] contenido, String nombreArchivo) {}
}
