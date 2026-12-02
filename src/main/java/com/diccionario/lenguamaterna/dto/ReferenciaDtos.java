package com.diccionario.lenguamaterna.dto;

public class ReferenciaDtos {

    /** Resumen devuelto por el servicio externo (Wikipedia). */
    public record ResumenExterno(
            String titulo,
            String resumen,
            String url
    ) {}

    /** Respuesta de la API del diccionario con la referencia externa de una palabra. */
    public record ReferenciaResponse(
            boolean disponible,
            String fuente,
            String titulo,
            String resumen,
            String url,
            String mensaje
    ) {}
}
