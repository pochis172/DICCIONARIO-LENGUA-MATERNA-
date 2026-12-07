package com.diccionario.lenguamaterna.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class ReferenciaConfig {

    /**
     * Cliente HTTP para consultar servicios externos de referencia.
     * Usa tiempos de espera cortos para que una caida del servicio externo
     * no deje colgada la API del diccionario.
     */
    @Bean
    public RestClient referenciaRestClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(4));

        return RestClient.builder()
                .requestFactory(factory)
                .defaultHeader("User-Agent", "DiccionarioLenguasMaternas/1.0 (proyecto academico)")
                .defaultHeader("Accept", "application/json")
                .build();
    }
}
