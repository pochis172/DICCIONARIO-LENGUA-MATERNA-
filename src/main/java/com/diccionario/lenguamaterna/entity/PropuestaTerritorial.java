package com.diccionario.lenguamaterna.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Propuesta de cambio territorial enviada por un EDITOR.
 * El EDITOR no modifica catalogos directamente: propone, y un ADMINISTRADOR
 * o SUPER_USUARIO revisa la propuesta y, si la aprueba, aplica el cambio
 * desde la gestion de catalogos.
 */
@Entity
@Table(name = "propuestas_territoriales")
public class PropuestaTerritorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** DEPARTAMENTO, PUEBLO, LENGUA o RELACION. */
    @Column(nullable = false, length = 20)
    private String tipo;

    @Column(nullable = false, length = 3000)
    private String descripcion;

    @Column(name = "fuente_nombre", length = 300)
    private String fuenteNombre;

    @Column(name = "fuente_url", length = 1000)
    private String fuenteUrl;

    /** PENDIENTE, APROBADA o RECHAZADA. */
    @Column(nullable = false, length = 20)
    private String estado = "PENDIENTE";

    @Column(name = "propuesto_por", nullable = false, length = 150)
    private String propuestoPor;

    @Column(name = "fecha_propuesta", nullable = false)
    private LocalDateTime fechaPropuesta = LocalDateTime.now();

    @Column(name = "revisado_por", length = 150)
    private String revisadoPor;

    @Column(name = "fecha_revision")
    private LocalDateTime fechaRevision;

    @Column(name = "observaciones_revision", length = 2000)
    private String observacionesRevision;

    public Long getId() { return id; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getFuenteNombre() { return fuenteNombre; }
    public void setFuenteNombre(String fuenteNombre) { this.fuenteNombre = fuenteNombre; }
    public String getFuenteUrl() { return fuenteUrl; }
    public void setFuenteUrl(String fuenteUrl) { this.fuenteUrl = fuenteUrl; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getPropuestoPor() { return propuestoPor; }
    public void setPropuestoPor(String propuestoPor) { this.propuestoPor = propuestoPor; }
    public LocalDateTime getFechaPropuesta() { return fechaPropuesta; }
    public String getRevisadoPor() { return revisadoPor; }
    public void setRevisadoPor(String revisadoPor) { this.revisadoPor = revisadoPor; }
    public LocalDateTime getFechaRevision() { return fechaRevision; }
    public void setFechaRevision(LocalDateTime fechaRevision) { this.fechaRevision = fechaRevision; }
    public String getObservacionesRevision() { return observacionesRevision; }
    public void setObservacionesRevision(String observacionesRevision) { this.observacionesRevision = observacionesRevision; }
}
