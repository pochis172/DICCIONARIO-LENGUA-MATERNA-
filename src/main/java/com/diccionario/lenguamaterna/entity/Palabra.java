package com.diccionario.lenguamaterna.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "palabras", indexes = {
    @Index(name = "idx_palabra_espanol", columnList = "palabra_espanol"),
    @Index(name = "idx_palabra_categoria", columnList = "categoria"),
    @Index(name = "idx_palabra_comunidad", columnList = "pueblo_comunidad"),
    @Index(name = "idx_palabra_region", columnList = "id_region")
})
public class Palabra {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_palabra")
    private Long id;

    @Column(name = "palabra_espanol", nullable = false, length = 120)
    private String espanol;

    @Column(nullable = false, length = 80)
    private String categoria;

    @Column(nullable = false, length = 500)
    private String significado;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_lengua", nullable = false)
    private Lengua lengua;

    @Column(name = "pueblo_comunidad", length = 100)
    private String puebloComunidad;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_region")
    private Region region;

    /** Informacion cultural documentada (opcional). */
    @Column(name = "informacion_cultural", columnDefinition = "TEXT")
    private String informacionCultural;

    /** Fuente documental de la palabra (opcional, pero requerida para contenido verificado). */
    @Column(name = "fuente_nombre", length = 300)
    private String fuenteNombre;

    @Column(name = "fuente_url", length = 1000)
    private String fuenteUrl;

    // ===== Flujo editorial (nulo = palabra anterior al flujo, publicada) =====
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_editorial", length = 20)
    private EstadoEditorial estadoEditorial;

    @Column(name = "creado_por", length = 150)
    private String creadoPor;

    @Column(name = "fecha_creacion")
    private java.time.LocalDateTime fechaCreacion;

    @Column(name = "modificado_por", length = 150)
    private String modificadoPor;

    @Column(name = "fecha_modificacion")
    private java.time.LocalDateTime fechaModificacion;

    @Column(name = "revisado_por", length = 150)
    private String revisadoPor;

    @Column(name = "fecha_revision")
    private java.time.LocalDateTime fechaRevision;

    @Column(name = "observaciones_revision", length = 2000)
    private String observacionesRevision;

    public Palabra() {}

    public boolean estaPublicada() {
        return estadoEditorial == null || estadoEditorial == EstadoEditorial.PUBLICADA;
    }

    public EstadoEditorial getEstadoEditorial() { return estadoEditorial; }
    public void setEstadoEditorial(EstadoEditorial estadoEditorial) { this.estadoEditorial = estadoEditorial; }
    public String getCreadoPor() { return creadoPor; }
    public void setCreadoPor(String creadoPor) { this.creadoPor = creadoPor; }
    public java.time.LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(java.time.LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
    public String getModificadoPor() { return modificadoPor; }
    public void setModificadoPor(String modificadoPor) { this.modificadoPor = modificadoPor; }
    public java.time.LocalDateTime getFechaModificacion() { return fechaModificacion; }
    public void setFechaModificacion(java.time.LocalDateTime fechaModificacion) { this.fechaModificacion = fechaModificacion; }
    public String getRevisadoPor() { return revisadoPor; }
    public void setRevisadoPor(String revisadoPor) { this.revisadoPor = revisadoPor; }
    public java.time.LocalDateTime getFechaRevision() { return fechaRevision; }
    public void setFechaRevision(java.time.LocalDateTime fechaRevision) { this.fechaRevision = fechaRevision; }
    public String getObservacionesRevision() { return observacionesRevision; }
    public void setObservacionesRevision(String observacionesRevision) { this.observacionesRevision = observacionesRevision; }

    public String getInformacionCultural() { return informacionCultural; }
    public void setInformacionCultural(String informacionCultural) { this.informacionCultural = informacionCultural; }
    public String getFuenteNombre() { return fuenteNombre; }
    public void setFuenteNombre(String fuenteNombre) { this.fuenteNombre = fuenteNombre; }
    public String getFuenteUrl() { return fuenteUrl; }
    public void setFuenteUrl(String fuenteUrl) { this.fuenteUrl = fuenteUrl; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEspanol() { return espanol; }
    public void setEspanol(String espanol) { this.espanol = espanol; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public String getSignificado() { return significado; }
    public void setSignificado(String significado) { this.significado = significado; }
    public Lengua getLengua() { return lengua; }
    public void setLengua(Lengua lengua) { this.lengua = lengua; }
    public String getPuebloComunidad() { return puebloComunidad; }
    public void setPuebloComunidad(String puebloComunidad) { this.puebloComunidad = puebloComunidad; }
    public Region getRegion() { return region; }
    public void setRegion(Region region) { this.region = region; }
}
