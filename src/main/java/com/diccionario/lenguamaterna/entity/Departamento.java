package com.diccionario.lenguamaterna.entity;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "departamentos")
public class Departamento {

    public static final String TIPO_DEPARTAMENTO = "DEPARTAMENTO";
    public static final String TIPO_DISTRITO_CAPITAL = "DISTRITO_CAPITAL";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_departamento")
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String nombre;

    /** Codigo DIVIPOLA (DANE) de dos digitos: identificador natural estable. */
    @Column(name = "codigo_dane", unique = true, length = 2)
    private String codigoDane;

    /** DEPARTAMENTO o DISTRITO_CAPITAL (Bogota D. C.). */
    @Column(name = "tipo_entidad", length = 30)
    private String tipoEntidad;

    @Column(name = "descripcion_geografica", columnDefinition = "TEXT")
    private String descripcionGeografica;

    @ManyToMany
    @JoinTable(
        name = "departamentos_regiones",
        joinColumns = @JoinColumn(name = "id_departamento"),
        inverseJoinColumns = @JoinColumn(name = "id_region")
    )
    private Set<Region> regiones = new HashSet<>();

    public Departamento() {
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCodigoDane() {
        return codigoDane;
    }

    public void setCodigoDane(String codigoDane) {
        this.codigoDane = codigoDane;
    }

    public String getTipoEntidad() {
        return tipoEntidad;
    }

    public void setTipoEntidad(String tipoEntidad) {
        this.tipoEntidad = tipoEntidad;
    }

    public String getDescripcionGeografica() {
        return descripcionGeografica;
    }

    public void setDescripcionGeografica(String descripcionGeografica) {
        this.descripcionGeografica = descripcionGeografica;
    }

    public Set<Region> getRegiones() {
        return regiones;
    }

    public void setRegiones(Set<Region> regiones) {
        this.regiones = regiones;
    }
}
