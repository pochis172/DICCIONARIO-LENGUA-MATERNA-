package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.ReferenciaDtos.ReferenciaResponse;
import com.diccionario.lenguamaterna.dto.ReferenciaDtos.ResumenExterno;
import com.diccionario.lenguamaterna.entity.Palabra;
import com.diccionario.lenguamaterna.repository.PalabraRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReferenciaServiceTest {

    @Mock
    private PalabraRepository palabraRepository;

    @Mock
    private WikipediaClient wikipediaClient;

    @InjectMocks
    private ReferenciaService referenciaService;

    private Palabra palabra(String espanol) {
        Palabra palabra = new Palabra();
        palabra.setId(1L);
        palabra.setEspanol(espanol);
        return palabra;
    }

    @Test
    void palabraInexistente_debeRetornar404SinConsultarWikipedia() {

        when(palabraRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> referenciaService.obtener(99L));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(wikipediaClient);
    }

    @Test
    void conArticulo_debeDevolverResumenDisponible() {

        when(palabraRepository.findById(1L)).thenReturn(Optional.of(palabra("Agua")));
        when(wikipediaClient.buscarResumen("Agua")).thenReturn(Optional.of(
                new ResumenExterno("Agua", "Sustancia cuyas moleculas...", "https://es.wikipedia.org/wiki/Agua")));

        ReferenciaResponse respuesta = referenciaService.obtener(1L);

        assertTrue(respuesta.disponible());
        assertEquals("Wikipedia", respuesta.fuente());
        assertEquals("Agua", respuesta.titulo());
        assertEquals("https://es.wikipedia.org/wiki/Agua", respuesta.url());
        assertNull(respuesta.mensaje());
    }

    @Test
    void sinArticulo_debeDevolverNoDisponibleConMensaje() {

        when(palabraRepository.findById(1L)).thenReturn(Optional.of(palabra("Yaku")));
        when(wikipediaClient.buscarResumen("Yaku")).thenReturn(Optional.empty());

        ReferenciaResponse respuesta = referenciaService.obtener(1L);

        assertFalse(respuesta.disponible());
        assertNotNull(respuesta.mensaje());
    }

    @Test
    void siWikipediaFalla_noDebeRomperLaApi() {

        when(palabraRepository.findById(1L)).thenReturn(Optional.of(palabra("Sol")));
        when(wikipediaClient.buscarResumen("Sol"))
                .thenThrow(new ResourceAccessException("sin conexion"));

        ReferenciaResponse respuesta = referenciaService.obtener(1L);

        assertFalse(respuesta.disponible());
        assertTrue(respuesta.mensaje().contains("No se pudo consultar Wikipedia"));
    }
}
