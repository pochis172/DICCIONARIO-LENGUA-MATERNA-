package com.diccionario.reportes.service;

import com.diccionario.reportes.dto.ReporteRequest;
import com.diccionario.reportes.dto.ReporteRequest.Traduccion;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.text.PDFTextStripper;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReporteServiceTest {

    @Test
    void generaUnaFichaA4ConLaInformacionDisponibleYSinAudio() throws IOException {
        ReporteService service = new ReporteService();
        byte[] pdf = service.generarPdf(new ReporteRequest(
                "Montaña",
                "Naturaleza",
                "Elevación natural de gran altura sobre el terreno.",
                "Quechua",
                "Quechua",
                "Región Andina",
                null,
                null,
                List.of(new Traduccion("Quechua", "Urku")),
                List.of("La montaña es alta.")
        ));
        writePdfArtifactIfRequested(pdf);

        assertTrue(new String(pdf, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-"));

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertEquals(1, document.getNumberOfPages());
            assertEquals(PDRectangle.A4.getWidth(), document.getPage(0).getMediaBox().getWidth());
            assertEquals(PDRectangle.A4.getHeight(), document.getPage(0).getMediaBox().getHeight());
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Urku"));
            assertTrue(text.contains("Traducción al español: Montaña"));
            assertTrue(text.contains("Lengua: Quechua"));
            assertTrue(text.contains("Categoría: Naturaleza"));
            assertTrue(text.contains("Elevación natural de gran altura"));
            assertTrue(text.contains("La montaña es alta."));
            assertTrue(text.contains("Nombre: Información no disponible."));
            assertTrue(text.contains("Región de la lengua: Región Andina"));
            assertTrue(text.contains("Fuente: registros del diccionario"));
            assertFalse(text.toLowerCase().contains("audio"));
            assertFalse(text.toLowerCase().contains("pronunciación"));
        }

    }

    private static void writePdfArtifactIfRequested(byte[] pdf) throws IOException {
        String output = System.getProperty("pdf.fixture.output");
        if (output != null && !output.isBlank()) {
            Path path = Path.of(output).toAbsolutePath();
            Files.createDirectories(path.getParent());
            Files.write(path, pdf);
        }
    }

    @Test
    void generaVariasPaginasSiHayMuchosEjemplosYRepresentaLosDatosAusentes()
            throws IOException {
        List<String> examples = IntStream.range(0, 90)
                .mapToObj(index -> "Ejemplo " + index
                        + " con una oración larga para comprobar el ajuste del contenido.")
                .toList();
        byte[] pdf = new ReporteService().generarPdf(new ReporteRequest(
                "Agua",
                null,
                null,
                "Quechua",
                null,
                null,
                null,
                null,
                List.of(),
                examples
        ));

        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertTrue(document.getNumberOfPages() > 1);
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Información no disponible."));
            assertTrue(text.contains("Ejemplo 89"));
            assertTrue(text.contains("Página 2"));
        }
    }
}
