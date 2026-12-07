package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.Departamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DepartamentoRepository extends JpaRepository<Departamento, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    List<Departamento> findAllByOrderByNombreAsc();

    Optional<Departamento> findByCodigoDane(String codigoDane);

    @Query("""
        select distinct d from Departamento d join d.regiones r
        where r.id = :regionId
        order by d.nombre asc
        """)
    List<Departamento> findByRegionId(@Param("regionId") Long regionId);
}
