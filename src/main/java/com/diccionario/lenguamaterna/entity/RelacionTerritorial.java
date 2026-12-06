package com.diccionario.lenguamaterna.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "relaciones_territoriales",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_relacion_departamento_pueblo_lengua",
        columnNames = {
            "id_departamento",
            "id_pueblo_comunidad",
            "id_lengua"
        }
    )
)
public class RelacionTerritorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_relacion_territorial")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_departamento", nullable = false)
    private Departamento departamento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_pueblo_comunidad", nullable = false)
    private PuebloComunidad puebloComunidad;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_lengua", nullable = false)
    private Lengua lengua;

    @Column(name = "fuente_nombre", length = 300)
    private String fuenteNombre;

    @Column(name = "fuente_url", length = 1000)
    private String fuenteUrl;

    @Column(columnDefinition = "TEXT")
    private String observaciones;

    public RelacionTerritorial() {
    }

    public Long getId() {
        return id;
    }

    public Departamento getDepartamento() {
        return departamento;
    }

    public void setDepartamento(Departamento departamento) {
        this.departamento = departamento;
    }

    public PuebloComunidad getPuebloComunidad() {
        return puebloComunidad;
    }

    public void setPuebloComunidad(PuebloComunidad puebloComunidad) {
        this.puebloComunidad = puebloComunidad;
    }

    public Lengua getLengua() {
        return lengua;
    }

    public void setLengua(Lengua lengua) {
        this.lengua = lengua;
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