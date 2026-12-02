package com.diccionario.reportes.service;

import com.diccionario.reportes.dto.ReporteRequest;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
public class ReporteService {

    public byte[] generarPdf(ReporteRequest request) {

        try (
                PDDocument document = new PDDocument();
                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            PDPage page = new PDPage();
            document.addPage(page);

            try (
                    PDPageContentStream contenido =
                            new PDPageContentStream(
                                    document,
                                    page
                            )
            ) {

                PDType1Font titulo =
                        new PDType1Font(
                                Standard14Fonts.FontName.HELVETICA_BOLD
                        );

                PDType1Font texto =
                        new PDType1Font(
                                Standard14Fonts.FontName.HELVETICA
                        );

                // TITULO
                contenido.beginText();
                contenido.setFont(titulo, 18);
                contenido.newLineAtOffset(70, 750);
                contenido.showText(
                        "Diccionario Virtual de Lenguas Maternas"
                );
                contenido.endText();

                // SUBTITULO
                contenido.beginText();
                contenido.setFont(titulo, 14);
                contenido.newLineAtOffset(70, 710);
                contenido.showText(
                        "Reporte de palabra"
                );
                contenido.endText();

                // PALABRA
                escribirLinea(
                        contenido,
                        texto,
                        670,
                        "Palabra: " + request.palabra()
                );

                // LENGUA
                escribirLinea(
                        contenido,
                        texto,
                        640,
                        "Lengua: " + request.lengua()
                );

                // TRADUCCION
                escribirLinea(
                        contenido,
                        texto,
                        610,
                        "Traduccion: " + request.traduccion()
                );

                // SIGNIFICADO
                String significado =
                        request.significado() == null
                                ? "Sin significado registrado"
                                : request.significado();

                escribirLinea(
                        contenido,
                        texto,
                        580,
                        "Significado: " + significado
                );
            }

            document.save(output);

            return output.toByteArray();

        } catch (IOException e) {

            throw new IllegalStateException(
                    "No fue posible generar el PDF",
                    e
            );
        }
    }

    private void escribirLinea(
            PDPageContentStream contenido,
            PDType1Font fuente,
            float posicionY,
            String texto
    ) throws IOException {

        contenido.beginText();
        contenido.setFont(fuente, 12);
        contenido.newLineAtOffset(70, posicionY);
        contenido.showText(texto);
        contenido.endText();
    }
}