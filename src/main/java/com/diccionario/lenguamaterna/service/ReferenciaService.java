package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.ReferenciaDtos.ReferenciaResponse;
import com.diccionario.lenguamaterna.dto.ReferenciaDtos.ResumenExterno;
import com.diccionario.lenguamaterna.entity.Palabra;
import com.diccionario.lenguamaterna.repository.PalabraRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
public class ReferenciaService {

    private static final String FUENTE = "Wikipedia";

    private final PalabraRepository palabraRepository;
    private final WikipediaClient wikipediaClient;

    public ReferenciaService(PalabraRepository palabraRepository, WikipediaClient wikipediaClient) {
        this.palabraRepository = palabraRepository;
        this.wikipediaClient = wikipediaClient;
    }

    /**
     * Consulta Wikipedia con la palabra en espanol. Si el servicio externo falla
     * o no hay articulo, responde con disponible = false y un mensaje, sin error.
     */
    @Transactional(readOnly = true)
    public ReferenciaResponse obtener(Long palabraId) {
        Palabra palabra = palabraRepository.findById(palabraId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Palabra no encontrada."));

        try {
            Optional<ResumenExterno> resumen = wikipediaClient.buscarResumen(palabra.getEspanol());

            return resumen
                    .map(r -> new ReferenciaResponse(true, FUENTE, r.titulo(), r.resumen(), r.url(), null))
                    .orElseGet(() -> new ReferenciaResponse(false, FUENTE, null, null, null,
                            "No se encontró un artículo de referencia para esta palabra."));
        } catch (RestClientException e) {
            return new ReferenciaResponse(false, FUENTE, null, null, null,
                    "No se pudo consultar Wikipedia en este momento. Inténtalo más tarde.");
        }
    }
}
