package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.PropuestaTerritorial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PropuestaTerritorialRepository extends JpaRepository<PropuestaTerritorial, Long> {

    List<PropuestaTerritorial> findAllByOrderByFechaPropuestaDesc();

    List<PropuestaTerritorial> findByPropuestoPorIgnoreCaseOrderByFechaPropuestaDesc(String propuestoPor);

    long countByEstado(String estado);

    long countByEstadoAndPropuestoPorIgnoreCase(String estado, String propuestoPor);
}
