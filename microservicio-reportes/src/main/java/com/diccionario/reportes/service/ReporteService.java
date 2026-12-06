package com.diccionario.reportes.service;

import com.diccionario.reportes.dto.ReporteRequest;
import com.diccionario.reportes.dto.ReporteRequest.Traduccion;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.PDPageContentStream.AppendMode;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class ReporteService {

    private static final float MARGIN = 44;
    private static final float CONTENT_WIDTH = PDRectangle.A4.getWidth() - MARGIN * 2;
    private static final float FOOTER_LIMIT = 56;
    private static final Color GREEN_DARK = new Color(25, 68, 51);
    private static final Color GREEN = new Color(47, 112, 78);
    private static final Color GREEN_PALE = new Color(238, 246, 239);
    private static final Color TEXT = new Color(42, 52, 45);
    private static final Color MUTED = new Color(98, 108, 100);
    private static final PDType1Font BODY_FONT =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font BOLD_FONT =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    public byte[] generarPdf(ReporteRequest request) {
        try (
                PDDocument document = new PDDocument();
                ByteArrayOutputStream output = new ByteArrayOutputStream()
        ) {
            Layout layout = new Layout(document);
            try {
                drawWordCard(layout, request);
                drawSection(layout, "Significado y definición", List.of(
                        valueOrUnavailable(request.significado())
                ));
                drawTranslations(layout, request);
                drawExamples(layout, request);
                drawSection(layout, "Pueblo indígena o comunidad", List.of(
                        "Nombre: " + valueOrUnavailable(request.puebloComunidad()),
                        request.puebloComunidad() == null || request.puebloComunidad().isBlank()
                                ? "Descripción cultural: Información no disponible."
                                : "Descripción cultural: No registrada en el diccionario."
                ));
                drawSection(layout, "Región", List.of(
                        "Asociada a la palabra: " + valueOrUnavailable(request.region()),
                        "Región de la lengua: " + valueOrUnavailable(request.regionLengua()),
                        "Información geográfica: No registrada en el diccionario."
                ));
                drawSection(layout, "Información complementaria", List.of(
                        "Familia lingüística: " + valueOrUnavailable(request.familiaLinguistica()),
                        "Imágenes: No hay imágenes verificadas disponibles para este registro."
                ));
            } finally {
                layout.close();
            }

            addFooters(document, layout.pages());
            document.save(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No fue posible generar el PDF", e);
        }
    }

    private void drawWordCard(Layout layout, ReporteRequest request) throws IOException {
        layout.ensureSpace(112);
        float top = layout.y;
        float height = 100;
        layout.stream.setNonStrokingColor(GREEN_PALE);
        layout.stream.setStrokingColor(new Color(205, 222, 209));
        layout.stream.addRect(MARGIN, top - height, CONTENT_WIDTH, height);
        layout.stream.fillAndStroke();

        String primaryTranslation = request.traducciones() == null
                ? null
                : request.traducciones().stream()
                        .filter(Objects::nonNull)
                        .filter(item -> request.lengua() != null
                                && request.lengua().equals(item.lengua()))
                        .map(Traduccion::traduccion)
                        .filter(value -> value != null && !value.isBlank())
                        .findFirst()
                        .orElseGet(() -> request.traducciones().stream()
                                .filter(Objects::nonNull)
                                .map(Traduccion::traduccion)
                                .filter(value -> value != null && !value.isBlank())
                                .findFirst()
                                .orElse(null));

        String title = valueOrUnavailable(primaryTranslation);
        float titleSize = fitFontSize(title, BOLD_FONT, 24, 16, CONTENT_WIDTH - 32);
        writeText(layout.stream, title, MARGIN + 16, top - 31, BOLD_FONT, titleSize, GREEN_DARK);
        writeText(
                layout.stream,
                "Traducción al español: " + valueOrUnavailable(request.palabra()),
                MARGIN + 16,
                top - 56,
                BODY_FONT,
                11,
                TEXT
        );
        writeText(
                layout.stream,
                "Lengua: " + valueOrUnavailable(request.lengua())
                        + "    Categoría: " + valueOrUnavailable(request.categoria()),
                MARGIN + 16,
                top - 78,
                BODY_FONT,
                10,
                MUTED
        );
        layout.y -= height + 12;
    }

    private void drawTranslations(Layout layout, ReporteRequest request) throws IOException {
        List<String> translations = request.traducciones() == null
                ? List.of()
                : request.traducciones().stream()
                        .filter(Objects::nonNull)
                        .map(item -> valueOrUnavailable(item.lengua())
                                + ": " + valueOrUnavailable(item.traduccion()))
                        .toList();
        drawSection(
                layout,
                "Traducciones registradas",
                translations.isEmpty()
                        ? List.of("Información no disponible.")
                        : translations
        );
    }

    private void drawExamples(Layout layout, ReporteRequest request) throws IOException {
        List<String> examples = request.ejemplos() == null
                ? List.of()
                : request.ejemplos().stream()
                        .filter(value -> value != null && !value.isBlank())
                        .map(value -> "- " + value.trim())
                        .toList();
        drawSection(
                layout,
                "Ejemplos de uso",
                examples.isEmpty()
                        ? List.of("Información no disponible.")
                        : examples
        );
    }

    private void drawSection(Layout layout, String title, List<String> paragraphs)
            throws IOException {
        layout.ensureSpace(42);
        layout.stream.setNonStrokingColor(GREEN_PALE);
        layout.stream.addRect(MARGIN, layout.y - 24, CONTENT_WIDTH, 24);
        layout.stream.fill();
        writeText(layout.stream, title, MARGIN + 12, layout.y - 16, BOLD_FONT, 11, GREEN_DARK);
        layout.y -= 36;

        for (String paragraph : paragraphs) {
            for (String line : wrapText(paragraph, BODY_FONT, 10, CONTENT_WIDTH - 26)) {
                layout.ensureSpace(16);
                writeText(layout.stream, line, MARGIN + 13, layout.y, BODY_FONT, 10, TEXT);
                layout.y -= 14;
            }
            layout.y -= 3;
        }
        layout.y -= 5;
    }

    private List<String> wrapText(String text, PDType1Font font, float fontSize, float maxWidth)
            throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFC)
                .replaceAll("\\p{Cntrl}+", " ")
                .trim();
        for (String word : normalized.split("\\s+")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (font.getStringWidth(candidate) * fontSize / 1000 <= maxWidth) {
                line.setLength(0);
                line.append(candidate);
                continue;
            }
            if (!line.isEmpty()) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (font.getStringWidth(word) * fontSize / 1000 <= maxWidth) {
                line.append(word);
            } else {
                for (int i = 0; i < word.length(); i++) {
                    String candidatePart = line.toString() + word.charAt(i);
                    if (!line.isEmpty()
                            && font.getStringWidth(candidatePart) * fontSize / 1000 > maxWidth) {
                        lines.add(line.toString());
                        line.setLength(0);
                    }
                    line.append(word.charAt(i));
                }
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines.isEmpty() ? List.of("") : lines;
    }

    private float fitFontSize(
            String text,
            PDType1Font font,
            float preferred,
            float minimum,
            float maxWidth
    ) throws IOException {
        float size = preferred;
        while (size > minimum && font.getStringWidth(text) * size / 1000 > maxWidth) {
            size -= 1;
        }
        return size;
    }

    private static void writeText(
            PDPageContentStream stream,
            String text,
            float x,
            float y,
            PDType1Font font,
            float fontSize,
            Color color
    ) throws IOException {
        stream.beginText();
        stream.setFont(font, fontSize);
        stream.setNonStrokingColor(color);
        stream.newLineAtOffset(x, y);
        stream.showText(Normalizer.normalize(text, Normalizer.Form.NFC)
                .replaceAll("\\p{Cntrl}+", " "));
        stream.endText();
    }

    private static String valueOrUnavailable(String value) {
        return value == null || value.isBlank()
                ? "Información no disponible."
                : value.trim();
    }

    private static void addFooters(PDDocument document, List<PDPage> pages) throws IOException {
        String date = LocalDate.now().format(
                DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-CO"))
        );
        for (int i = 0; i < pages.size(); i++) {
            try (PDPageContentStream stream = new PDPageContentStream(
                    document,
                    pages.get(i),
                    AppendMode.APPEND,
                    true,
                    true
            )) {
                stream.setStrokingColor(new Color(219, 226, 220));
                stream.setLineWidth(0.6f);
                stream.moveTo(MARGIN, 46);
                stream.lineTo(PDRectangle.A4.getWidth() - MARGIN, 46);
                stream.stroke();
                writeText(
                        stream,
                        "Diccionario de Lenguas Maternas | Generado " + date
                                + " | Fuente: registros del diccionario",
                        MARGIN,
                        32,
                        BODY_FONT,
                        7.5f,
                        MUTED
                );
                String pageNumber = "Página " + (i + 1);
                float textWidth = BODY_FONT.getStringWidth(pageNumber) * 7.5f / 1000;
                writeText(
                        stream,
                        pageNumber,
                        PDRectangle.A4.getWidth() - MARGIN - textWidth,
                        32,
                        BODY_FONT,
                        7.5f,
                        MUTED
                );
            }
        }
    }

    private static final class Layout implements AutoCloseable {
        private final PDDocument document;
        private final List<PDPage> pages = new ArrayList<>();
        private PDPageContentStream stream;
        private float y;

        private Layout(PDDocument document) throws IOException {
            this.document = document;
            addPage();
        }

        private void ensureSpace(float height) throws IOException {
            if (y - height < FOOTER_LIMIT) {
                addPage();
            }
        }

        private void addPage() throws IOException {
            if (stream != null) {
                stream.close();
            }
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            pages.add(page);
            stream = new PDPageContentStream(document, page);
            stream.setNonStrokingColor(GREEN_DARK);
            stream.addRect(0, PDRectangle.A4.getHeight() - 94, PDRectangle.A4.getWidth(), 94);
            stream.fill();
            stream.setNonStrokingColor(GREEN);
            stream.addRect(MARGIN, 770, 40, 40);
            stream.fill();
            writeText(stream, "DM", MARGIN + 6, 784, BOLD_FONT, 15, Color.WHITE);
            writeText(
                    stream,
                    "Diccionario de Lenguas Maternas",
                    MARGIN + 53,
                    794,
                    BOLD_FONT,
                    16,
                    Color.WHITE
            );
            writeText(
                    stream,
                    "Ficha de palabra",
                    MARGIN + 53,
                    775,
                    BODY_FONT,
                    10,
                    new Color(226, 239, 228)
            );
            y = 730;
        }

        private List<PDPage> pages() {
            return List.copyOf(pages);
        }

        @Override
        public void close() throws IOException {
            if (stream != null) {
                stream.close();
                stream = null;
            }
        }
    }
}
