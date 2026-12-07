package com.diccionario.lenguamaterna.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "pueblos_comunidades",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_pueblo_comunidad_nombre",
            columnNames = "nombre"
        )
    }
)
public class PuebloComunidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pueblo_comunidad")
    private Long id;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    /** Clasificacion del registro. Ver {@link TipoPuebloComunidad}. */
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", length = 40)
    private TipoPuebloComunidad tipo;

    @Column(name = "descripcion_cultural", columnDefinition = "TEXT")
    private String descripcionCultural;

    @Column(name = "fuente_nombre", length = 300)
    private String fuenteNombre;

    @Column(name = "fuente_url", length = 1000)
    private String fuenteUrl;

    @Column(name = "observaciones", columnDefinition = "TEXT")
    private String observaciones;

    public PuebloComunidad() {
    }

    public PuebloComunidad(String nombre) {
        this.nombre = nombre;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public TipoPuebloComunidad getTipo() {
        return tipo;
    }

    public void setTipo(TipoPuebloComunidad tipo) {
        this.tipo = tipo;
    }

    public String getDescripcionCultural() {
        return descripcionCultural;
    }

    public void setDescripcionCultural(String descripcionCultural) {
        this.descripcionCultural = descripcionCultural;
    }

    public String getFuenteNombre() {
        return fuenteNombre;
    }

    public void setFuenteNombre(String fuenteNombre) {
        this.fuenteNombre = fuenteNombre;
    }

    public String getFuenteUrl() {
        return fuenteUrl;
    }

    public void setFuenteUrl(String fuenteUrl) {
        this.fuenteUrl = fuenteUrl;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}
