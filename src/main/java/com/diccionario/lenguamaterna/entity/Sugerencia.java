package com.diccionario.lenguamaterna.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "sugerencias")
public class Sugerencia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sugerencia")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "palabra_sugerida", nullable = false, length = 100)
    private String palabraSugerida;

    @Column(name = "posible_traduccion", length = 150)
    private String posibleTraduccion;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_lengua")
    private Lengua lengua;

    @Column(length = 255)
    private String descripcion;

    @Column(length = 500)
    private String significado;

    @Column(length = 255)
    private String ejemplo;

    @Column(length = 80)
    private String categoria;

    @Column(nullable = false, length = 20)
    private String estado = "PENDIENTE";

    @Column(nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    @Column(length = 255)
    private String motivoRechazo;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_revisor")
    private Usuario revisor;

    private LocalDateTime fechaRevision;

    public Sugerencia() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getPalabraSugerida() { return palabraSugerida; }
    public void setPalabraSugerida(String palabraSugerida) { this.palabraSugerida = palabraSugerida; }
    public String getPosibleTraduccion() { return posibleTraduccion; }
    public void setPosibleTraduccion(String posibleTraduccion) { this.posibleTraduccion = posibleTraduccion; }
    public Lengua getLengua() { return lengua; }
    public void setLengua(Lengua lengua) { this.lengua = lengua; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getSignificado() { return significado; }
    public void setSignificado(String significado) { this.significado = significado; }
    public String getEjemplo() { return ejemplo; }
    public void setEjemplo(String ejemplo) { this.ejemplo = ejemplo; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
    public String getMotivoRechazo() { return motivoRechazo; }
    public void setMotivoRechazo(String motivoRechazo) { this.motivoRechazo = motivoRechazo; }
    public Usuario getRevisor() { return revisor; }
    public void setRevisor(Usuario revisor) { this.revisor = revisor; }
    public LocalDateTime getFechaRevision() { return fechaRevision; }
    public void setFechaRevision(LocalDateTime fechaRevision) { this.fechaRevision = fechaRevision; }
}
