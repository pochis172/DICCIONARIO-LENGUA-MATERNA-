package com.diccionario.lenguamaterna.entity;

import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.CategoriaManual;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Modulo;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Origen;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Resultado;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion;
import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Registro unico de auditoria del sistema.
 *
 * - origen AUTOMATICO: lo genera el backend al ejecutarse una operacion
 *   (usuario autenticado, rol, modulo, accion, resultado y codigo HTTP).
 * - origen MANUAL: nota escrita por un administrador; nunca se presenta como
 *   una accion ejecutada por el sistema (titulo, categoria y fecha del evento).
 *
 * Es inmutable: no hay endpoints de edicion ni borrado, Hibernate lo trata
 * como solo lectura una vez guardado y los callbacks impiden actualizarlo o
 * eliminarlo desde JPA. Nunca guarda contrasenas, tokens ni cuerpos de
 * peticion: solo descripciones redactadas por el propio sistema.
 *
 * Usa datos "instantanea" (correo, nombre y rol del momento) en vez de claves
 * foraneas, para que el historial se conserve aunque la cuenta cambie.
 */
@Entity
@Immutable
@Table(name = "registro_auditoria", indexes = {
    @Index(name = "idx_auditoria_fecha", columnList = "fecha"),
    @Index(name = "idx_auditoria_usuario", columnList = "usuario_correo"),
    @Index(name = "idx_auditoria_modulo", columnList = "modulo"),
    @Index(name = "idx_auditoria_tipo", columnList = "tipo_accion")
})
public class RegistroAuditoria {

    /** Procedencia de los registros copiados de las tablas de historial anteriores. */
    public static final String FUENTE_HISTORIAL_ANTERIOR = "HISTORIAL_ANTERIOR";
    public static final String FUENTE_SISTEMA = "SISTEMA";
    public static final String FUENTE_MANUAL = "MANUAL";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fecha = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private Origen origen;

    /** SISTEMA (backend), HISTORIAL_ANTERIOR (copiado de tablas previas) o MANUAL. */
    @Column(nullable = false, length = 30, updatable = false)
    private String fuente;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_accion", nullable = false, length = 40, updatable = false)
    private TipoAccion tipoAccion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private Modulo modulo;

    @Column(nullable = false, length = 1000, updatable = false)
    private String descripcion;

    /** Null en los registros manuales: no son operaciones ejecutadas. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20, updatable = false)
    private Resultado resultado;

    @Column(name = "codigo_http", updatable = false)
    private Integer codigoHttp;

    /** Motivo del fallo tal como lo explico el sistema al usuario (sin datos internos). */
    @Column(length = 500, updatable = false)
    private String motivo;

    /** Metodo y plantilla de la ruta (p. ej. PATCH /api/admin/cuentas/{id}/rol); sin parametros de consulta. */
    @Column(length = 200, updatable = false)
    private String operacion;

    /** Identificador del elemento afectado, si la operacion lo indica. */
    @Column(length = 80, updatable = false)
    private String entidad;

    @Column(name = "usuario_correo", length = 150, updatable = false)
    private String usuarioCorreo;

    @Column(name = "usuario_nombre", length = 120, updatable = false)
    private String usuarioNombre;

    @Column(name = "usuario_rol", length = 30, updatable = false)
    private String usuarioRol;

    // ----- Solo registros manuales -----

    @Column(length = 150, updatable = false)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(length = 40, updatable = false)
    private CategoriaManual categoria;

    @Column(name = "fecha_evento", updatable = false)
    private LocalDate fechaEvento;

    @Column(length = 2000, updatable = false)
    private String observaciones;

    @PreUpdate
    @PreRemove
    void impedirCambios() {
        throw new UnsupportedOperationException("Los registros de auditoría no se pueden modificar ni eliminar.");
    }

    public Long getId() { return id; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public Origen getOrigen() { return origen; }
    public void setOrigen(Origen origen) { this.origen = origen; }
    public String getFuente() { return fuente; }
    public void setFuente(String fuente) { this.fuente = fuente; }
    public TipoAccion getTipoAccion() { return tipoAccion; }
    public void setTipoAccion(TipoAccion tipoAccion) { this.tipoAccion = tipoAccion; }
    public Modulo getModulo() { return modulo; }
    public void setModulo(Modulo modulo) { this.modulo = modulo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Resultado getResultado() { return resultado; }
    public void setResultado(Resultado resultado) { this.resultado = resultado; }
    public Integer getCodigoHttp() { return codigoHttp; }
    public void setCodigoHttp(Integer codigoHttp) { this.codigoHttp = codigoHttp; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public String getOperacion() { return operacion; }
    public void setOperacion(String operacion) { this.operacion = operacion; }
    public String getEntidad() { return entidad; }
    public void setEntidad(String entidad) { this.entidad = entidad; }
    public String getUsuarioCorreo() { return usuarioCorreo; }
    public void setUsuarioCorreo(String usuarioCorreo) { this.usuarioCorreo = usuarioCorreo; }
    public String getUsuarioNombre() { return usuarioNombre; }
    public void setUsuarioNombre(String usuarioNombre) { this.usuarioNombre = usuarioNombre; }
    public String getUsuarioRol() { return usuarioRol; }
    public void setUsuarioRol(String usuarioRol) { this.usuarioRol = usuarioRol; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public CategoriaManual getCategoria() { return categoria; }
    public void setCategoria(CategoriaManual categoria) { this.categoria = categoria; }
    public LocalDate getFechaEvento() { return fechaEvento; }
    public void setFechaEvento(LocalDate fechaEvento) { this.fechaEvento = fechaEvento; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
}
