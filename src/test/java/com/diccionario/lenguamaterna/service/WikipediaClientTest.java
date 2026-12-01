package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.ReferenciaDtos.ResumenExterno;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Prueba de integracion del cliente HTTP con un servidor simulado:
 * se valida la peticion real (URL codificada, GET) y la lectura del JSON.
 */
class WikipediaClientTest {

    private static final String BASE = "https://wikipedia.test/summary/";

    private MockRestServiceServer servidor;
    private WikipediaClient cliente;

    @BeforeEach
    void preparar() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        cliente = new WikipediaClient(builder.build(), BASE);
    }

    @Test
    void respuestaCorrecta_debeLeerTituloResumenYUrl() {

        servidor.expect(requestTo(BASE + "Monta%C3%B1a"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"type":"standard","title":"Montaña",
                         "extract":"Una montaña es una elevación del terreno.",
                         "content_urls":{"desktop":{"page":"https://es.wikipedia.org/wiki/Monta%C3%B1a"}}}
                        """, MediaType.APPLICATION_JSON));

        Optional<ResumenExterno> resultado = cliente.buscarResumen("Montaña");

        assertTrue(resultado.isPresent());
        assertEquals("Montaña", resultado.get().titulo());
        assertTrue(resultado.get().resumen().startsWith("Una montaña"));
        assertEquals("https://es.wikipedia.org/wiki/Monta%C3%B1a", resultado.get().url());
        servidor.verify();
    }

    @Test
    void articuloInexistente_debeDevolverVacio() {

        servidor.expect(requestTo(BASE + "Yaku"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertTrue(cliente.buscarResumen("Yaku").isEmpty());
    }

    @Test
    void paginaDeDesambiguacion_debeDevolverVacio() {

        servidor.expect(requestTo(BASE + "Sol"))
                .andRespond(withSuccess("""
                        {"type":"disambiguation","title":"Sol","extract":"Sol puede referirse a:"}
                        """, MediaType.APPLICATION_JSON));

        assertTrue(cliente.buscarResumen("Sol").isEmpty());
    }

    @Test
    void errorDelServidor_debeLanzarRestClientException() {

        servidor.expect(requestTo(BASE + "Casa"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(RestClientException.class, () -> cliente.buscarResumen("Casa"));
    }
}
