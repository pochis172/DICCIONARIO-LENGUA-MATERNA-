package com.diccionario.lenguamaterna.dto;

import java.util.List;

public record ReporteMicroservicioRequest(
        String palabra,
        String categoria,
        String significado,
        String lengua,
        String familiaLinguistica,
        String regionLengua,
        String puebloComunidad,
        String region,
        List<Traduccion> traducciones,
        List<String> ejemplos
) {

    public record Traduccion(String lengua, String traduccion) {}
}