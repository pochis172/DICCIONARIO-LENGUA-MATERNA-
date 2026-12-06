package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.PuebloComunidad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PuebloComunidadRepository
        extends JpaRepository<PuebloComunidad, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(
            String nombre,
            Long id
    );

    List<PuebloComunidad> findAllByOrderByNombreAsc();
}