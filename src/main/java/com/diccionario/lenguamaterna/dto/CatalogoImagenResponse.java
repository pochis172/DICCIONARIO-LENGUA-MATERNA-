package com.diccionario.lenguamaterna.dto;

public record CatalogoImagenResponse(
    Long id,
    String tipo,
    Long entidadId,
    String nombre,
    String imagenUrl,
    String descripcion,
    String fuenteNombre,
    String fuenteUrl,
    boolean tieneImagen
) {}