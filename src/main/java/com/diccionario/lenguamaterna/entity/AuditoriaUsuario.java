package com.diccionario.lenguamaterna.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "historial_administracion_usuarios")
public class AuditoriaUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_actor", nullable = false)
    private Usuario actor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 30)
    private String accion;

    @Column(name = "rol_anterior", length = 30)
    private String rolAnterior;

    @Column(name = "rol_nuevo", length = 30)
    private String rolNuevo;

    @Column(name = "estado_anterior")
    private Boolean estadoAnterior;

    @Column(name = "estado_nuevo")
    private Boolean estadoNuevo;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    public Long getId() { return id; }
    public Usuario getActor() { return actor; }
    public void setActor(Usuario actor) { this.actor = actor; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getAccion() { return accion; }
    public void setAccion(String accion) { this.accion = accion; }
    public String getRolAnterior() { return rolAnterior; }
    public void setRolAnterior(String rolAnterior) { this.rolAnterior = rolAnterior; }
    public String getRolNuevo() { return rolNuevo; }
    public void setRolNuevo(String rolNuevo) { this.rolNuevo = rolNuevo; }
    public Boolean getEstadoAnterior() { return estadoAnterior; }
    public void setEstadoAnterior(Boolean estadoAnterior) { this.estadoAnterior = estadoAnterior; }
    public Boolean getEstadoNuevo() { return estadoNuevo; }
    public void setEstadoNuevo(Boolean estadoNuevo) { this.estadoNuevo = estadoNuevo; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
}
