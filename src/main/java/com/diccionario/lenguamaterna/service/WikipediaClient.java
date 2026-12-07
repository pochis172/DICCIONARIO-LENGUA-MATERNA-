package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.ReferenciaDtos.ResumenExterno;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

/**
 * Cliente del servicio externo Wikipedia (API REST, sin clave).
 * Devuelve el resumen de un articulo en espanol.
 */
@Component
public class WikipediaClient {

    private final RestClient restClient;
    private final String urlBase;

    public WikipediaClient(
            RestClient referenciaRestClient,
            @Value("${referencia.wikipedia.url:https://es.wikipedia.org/api/rest_v1/page/summary/}")
            String urlBase
    ) {
        this.restClient = referenciaRestClient;
        this.urlBase = urlBase;
    }

    /**
     * @return el resumen si existe un articulo con ese titulo; vacio si no existe
     *         o si es una pagina de desambiguacion.
     * @throws org.springframework.web.client.RestClientException si el servicio no responde
     */
    public Optional<ResumenExterno> buscarResumen(String titulo) {
        String ruta = urlBase + UriUtils.encodePathSegment(titulo.trim(), StandardCharsets.UTF_8);

        Map<String, Object> cuerpo;
        try {
            cuerpo = restClient.get()
                    .uri(java.net.URI.create(ruta))
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }

        if (cuerpo == null) {
            return Optional.empty();
        }

        String tipo = texto(cuerpo.get("type"));
        String extracto = texto(cuerpo.get("extract"));
        if ("disambiguation".equals(tipo) || extracto == null || extracto.isBlank()) {
            return Optional.empty();
        }

        return Optional.of(new ResumenExterno(
                texto(cuerpo.get("title")) != null ? texto(cuerpo.get("title")) : titulo,
                extracto,
                urlPagina(cuerpo.get("content_urls"))
        ));
    }

    @SuppressWarnings("unchecked")
    private String urlPagina(Object contentUrls) {
        if (contentUrls instanceof Map<?, ?> urls
                && urls.get("desktop") instanceof Map<?, ?> desktop) {
            return texto(((Map<String, Object>) desktop).get("page"));
        }
        return null;
    }

    private String texto(Object valor) {
        return valor instanceof String s ? s : null;
    }
}
