package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.ReporteMicroservicioRequest;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReporteMicroservicioClientTest {

    private static final byte[] PDF =
            "%PDF-1.7\ncontenido de prueba".getBytes(StandardCharsets.US_ASCII);

    @Test
    void noGeneraPdfSiNoHaySecretoInternoConfigurado() {
        ReporteMicroservicioClient client =
                new ReporteMicroservicioClient("http://localhost:8081", "");

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> client.generarPdf(null)
                );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
    }

    @Test
    void enviaLosDatosAlMicroservicioYDevuelveElPdf() throws IOException {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> contentType = new AtomicReference<>();
        AtomicReference<String> accept = new AtomicReference<>();
        AtomicReference<String> internalToken = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();

        HttpServer server = HttpServer.create(
                new InetSocketAddress("localhost", 0),
                0
        );
        server.createContext("/api/reportes/pdf", exchange -> {
            method.set(exchange.getRequestMethod());
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            accept.set(exchange.getRequestHeaders().getFirst("Accept"));
            internalToken.set(exchange.getRequestHeaders().getFirst("X-Internal-Token"));
            body.set(new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            ));
            exchange.getResponseHeaders().set("Content-Type", "application/pdf");
            exchange.sendResponseHeaders(200, PDF.length);
            exchange.getResponseBody().write(PDF);
            exchange.close();
        });
        server.start();

        try {
            ReporteMicroservicioClient client =
                    new ReporteMicroservicioClient(
                            "http://localhost:" + server.getAddress().getPort(),
                            "test-token-for-internal-report-service-32chars"
                    );

            byte[] generated = client.generarPdf(
                    new ReporteMicroservicioRequest(
                            "Agua",
                            "Naturaleza",
                            "Líquido vital",
                            "Quechua",
                            "Quechua",
                            "Andes",
                            null,
                            null,
                            List.of(new ReporteMicroservicioRequest.Traduccion("Quechua", "Yaku")),
                            List.of("Yaku upyana")
                    )
            );

            assertArrayEquals(PDF, generated);
            assertEquals("POST", method.get());
            assertTrue(contentType.get().startsWith("application/json"));
            assertTrue(accept.get().contains("application/pdf"));
            assertEquals(
                    "test-token-for-internal-report-service-32chars",
                    internalToken.get()
            );
            assertTrue(body.get().contains("\"palabra\":\"Agua\""));
            assertTrue(body.get().contains("\"lengua\":\"Quechua\""));
            assertTrue(body.get().contains("\"traduccion\":\"Yaku\""));
            org.junit.jupiter.api.Assertions.assertFalse(body.get().contains("\"audios\""));
        } finally {
            server.stop(0);
        }
    }
}
