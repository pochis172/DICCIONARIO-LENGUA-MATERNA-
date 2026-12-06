package com.diccionario.reportes.service;

import com.diccionario.reportes.dto.ReporteRequest;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReporteServiceTest {

    @Test
    void generaUnPdfValidoConLosDatosDeLaPalabra() throws IOException {
        ReporteService service = new ReporteService();
        byte[] pdf = service.generarPdf(
                new ReporteRequest(
                        "Árbol",
                        "Quechua",
                        "Sach'a",
                        "Planta con raíces"
                )
        );

        assertTrue(
                new String(pdf, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")
        );

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertEquals(1, document.getNumberOfPages());
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Palabra: Árbol"));
            assertTrue(text.contains("Lengua: Quechua"));
            assertTrue(text.contains("Traduccion: Sach'a"));
            assertTrue(text.contains("Significado: Planta con raíces"));
        }
    }
}
