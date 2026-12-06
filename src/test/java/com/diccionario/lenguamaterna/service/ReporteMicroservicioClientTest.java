package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.ReporteMicroservicioRequest;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReporteMicroservicioClientTest {

    private static final byte[] PDF =
            "%PDF-1.7\ncontenido de prueba".getBytes(StandardCharsets.US_ASCII);

    @Test
    void enviaLosDatosAlMicroservicioYDevuelveElPdf() throws IOException {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> contentType = new AtomicReference<>();
        AtomicReference<String> accept = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();

        HttpServer server = HttpServer.create(
                new InetSocketAddress("localhost", 0),
                0
        );
        server.createContext("/api/reportes/pdf", exchange -> {
            method.set(exchange.getRequestMethod());
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            accept.set(exchange.getRequestHeaders().getFirst("Accept"));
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
                            "http://localhost:" + server.getAddress().getPort()
                    );

            byte[] generated = client.generarPdf(
                    new ReporteMicroservicioRequest(
                            "Agua",
                            "Quechua",
                            "Yaku",
                            "Líquido vital"
                    )
            );

            assertArrayEquals(PDF, generated);
            assertEquals("POST", method.get());
            assertTrue(contentType.get().startsWith("application/json"));
            assertTrue(accept.get().contains("application/pdf"));
            assertTrue(body.get().contains("\"palabra\":\"Agua\""));
            assertTrue(body.get().contains("\"lengua\":\"Quechua\""));
            assertTrue(body.get().contains("\"traduccion\":\"Yaku\""));
        } finally {
            server.stop(0);
        }
    }
}
