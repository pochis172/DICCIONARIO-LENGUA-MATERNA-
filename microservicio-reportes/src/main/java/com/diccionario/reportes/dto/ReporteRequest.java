package com.diccionario.reportes.dto;

import jakarta.validation.constraints.NotBlank;

public record ReporteRequest(

        @NotBlank
        String palabra,

        @NotBlank
        String lengua,

        @NotBlank
        String traduccion,

        String significado

) {
}