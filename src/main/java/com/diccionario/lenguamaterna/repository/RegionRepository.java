package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.Region;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegionRepository extends JpaRepository<Region, Long> {
    Optional<Region> findByNombreIgnoreCase(String nombre);
    List<Region> findAllByOrderByNombreAsc();
    Optional<Region> findByCodigo(String codigo);
    List<Region> findByCodigoIsNotNullOrderByNombreAsc();
}
