package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.ReporteMicroservicioRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReporteMicroservicioClient {

    private static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";
    private static final int MIN_INTERNAL_TOKEN_LENGTH = 32;

    private final RestClient restClient;
    private final String internalToken;

    public ReporteMicroservicioClient(
            @Value("${microservicio.reportes.url:http://localhost:8081}")
            String urlMicroservicio,
            @Value("${microservicio.reportes.token:}")
            String internalToken
    ) {

        this.restClient =
                RestClient.builder()
                        .baseUrl(urlMicroservicio)
                        .build();
        this.internalToken = internalToken;
    }

    public byte[] generarPdf(
            ReporteMicroservicioRequest request
    ) {
        if (internalToken == null || internalToken.length() < MIN_INTERNAL_TOKEN_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "La integración con el microservicio de reportes requiere un secreto interno de al menos 32 caracteres."
            );
        }

        try {

            byte[] pdf =
                    restClient
                            .post()
                            .uri("/api/reportes/pdf")
                            .header(INTERNAL_TOKEN_HEADER, internalToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .accept(MediaType.APPLICATION_PDF)
                            .body(request)
                            .retrieve()
                            .body(byte[].class);

            if (pdf == null || pdf.length == 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "El microservicio devolvio un PDF vacio."
                );
            }

            return pdf;

        } catch (RestClientResponseException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "El microservicio de reportes rechazó la generación del documento.",
                    e
            );
        } catch (RestClientException e) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "El microservicio de reportes no esta disponible.",
                    e
            );
        }
    }
}