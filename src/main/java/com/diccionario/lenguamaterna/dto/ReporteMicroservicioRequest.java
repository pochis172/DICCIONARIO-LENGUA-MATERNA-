package com.diccionario.lenguamaterna.dto;

public record ReporteMicroservicioRequest(
        String palabra,
        String lengua,
        String traduccion,
        String significado
) {
}