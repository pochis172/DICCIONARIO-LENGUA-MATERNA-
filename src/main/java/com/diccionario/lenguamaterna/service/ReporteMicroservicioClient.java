package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.ReporteMicroservicioRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReporteMicroservicioClient {

    private final RestClient restClient;

    public ReporteMicroservicioClient(
            @Value("${microservicio.reportes.url:http://localhost:8081}")
            String urlMicroservicio
    ) {

        this.restClient =
                RestClient.builder()
                        .baseUrl(urlMicroservicio)
                        .build();
    }

    public byte[] generarPdf(
            ReporteMicroservicioRequest request
    ) {

        try {

            byte[] pdf =
                    restClient
                            .post()
                            .uri("/api/reportes/pdf")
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

        } catch (RestClientException e) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "El microservicio de reportes no esta disponible.",
                    e
            );
        }
    }
}