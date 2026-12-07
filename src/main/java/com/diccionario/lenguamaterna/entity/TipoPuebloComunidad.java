package com.diccionario.lenguamaterna.entity;

/**
 * Clasificacion de los registros del catalogo de pueblos y comunidades.
 * Las lenguas se gestionan en su propia entidad ({@link Lengua}).
 */
public enum TipoPuebloComunidad {

    PUEBLO_INDIGENA("Pueblo indígena"),
    COMUNIDAD_LINGUISTICA("Comunidad lingüística"),
    OTRA_COMUNIDAD_CULTURAL("Otra comunidad cultural");

    private final String descripcion;

    TipoPuebloComunidad(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
