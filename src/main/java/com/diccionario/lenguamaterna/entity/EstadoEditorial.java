package com.diccionario.lenguamaterna.entity;

/**
 * Estado editorial de una palabra.
 *
 * Flujo: BORRADOR -> EN_REVISION -> PUBLICADA | RECHAZADA (-> BORRADOR).
 * Las palabras anteriores a este flujo tienen estado nulo y se consideran
 * publicadas, para no ocultar contenido existente.
 */
public enum EstadoEditorial {
    BORRADOR,
    EN_REVISION,
    PUBLICADA,
    RECHAZADA
}
