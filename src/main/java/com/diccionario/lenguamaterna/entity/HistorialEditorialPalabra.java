package com.diccionario.lenguamaterna.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Historial inmutable de cambios editoriales. Guarda el ID de la palabra sin
 * clave foranea para conservar el registro aunque la palabra se elimine.
 */
@Entity
@Table(name = "historial_editorial_palabras", indexes = {
    @Index(name = "idx_hist_editorial_palabra", columnList = "id_palabra")
})
public class HistorialEditorialPalabra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_palabra", nullable = false)
    private Long palabraId;

    @Column(name = "palabra_espanol", length = 120)
    private String palabraEspanol;

    @Column(nullable = false, length = 40)
    private String accion;

    @Column(name = "estado_anterior", length = 20)
    private String estadoAnterior;

    @Column(name = "estado_nuevo", length = 20)
    private String estadoNuevo;

    @Column(name = "usuario_correo", nullable = false, length = 150)
    private String usuarioCorreo;

    @Column(name = "usuario_rol", length = 30)
    private String usuarioRol;

    @Column(length = 2000)
    private String observaciones;

    @Column(nullable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    public Long getId() { return id; }
    public Long getPalabraId() { return palabraId; }
    public void setPalabraId(Long palabraId) { this.palabraId = palabraId; }
    public String getPalabraEspanol() { return palabraEspanol; }
    public void setPalabraEspanol(String palabraEspanol) { this.palabraEspanol = palabraEspanol; }
    public String getAccion() { return accion; }
    public void setAccion(String accion) { this.accion = accion; }
    public String getEstadoAnterior() { return estadoAnterior; }
    public void setEstadoAnterior(String estadoAnterior) { this.estadoAnterior = estadoAnterior; }
    public String getEstadoNuevo() { return estadoNuevo; }
    public void setEstadoNuevo(String estadoNuevo) { this.estadoNuevo = estadoNuevo; }
    public String getUsuarioCorreo() { return usuarioCorreo; }
    public void setUsuarioCorreo(String usuarioCorreo) { this.usuarioCorreo = usuarioCorreo; }
    public String getUsuarioRol() { return usuarioRol; }
    public void setUsuarioRol(String usuarioRol) { this.usuarioRol = usuarioRol; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public LocalDateTime getFecha() { return fecha; }
}
