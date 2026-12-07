package com.diccionario.reportes.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record ReporteRequest(

        @NotBlank
        String palabra,

        String categoria,

        String significado,

        @NotBlank
        String lengua,

        String familiaLinguistica,

        String regionLengua,

        String puebloComunidad,

        String region,

        List<Traduccion> traducciones,

        List<String> ejemplos

) {
    public record Traduccion(String lengua, String traduccion) {
    }

}