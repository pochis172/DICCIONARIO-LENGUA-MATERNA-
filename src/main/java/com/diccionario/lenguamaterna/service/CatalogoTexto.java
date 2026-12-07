package com.diccionario.lenguamaterna.service;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Utilidades para comparar nombres de catalogos de forma estable:
 * ignora mayusculas, tildes, dieresis, signos de puntuacion y espacios repetidos.
 * Ejemplo: "Bogotá, D.C." y "Bogota D. C." producen la misma clave.
 */
public final class CatalogoTexto {

    private CatalogoTexto() {
    }

    public static String clave(String valor) {
        if (valor == null) {
            return "";
        }
        return Normalizer.normalize(valor, Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "")
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", " ")
            .trim();
    }

    public static boolean mismoNombre(String a, String b) {
        return !clave(a).isEmpty() && clave(a).equals(clave(b));
    }

    public static String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
