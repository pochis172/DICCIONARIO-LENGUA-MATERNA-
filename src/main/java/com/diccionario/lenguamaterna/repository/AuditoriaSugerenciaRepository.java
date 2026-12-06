package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.AuditoriaSugerencia;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaSugerenciaRepository extends JpaRepository<AuditoriaSugerencia, Long> {

    java.util.List<AuditoriaSugerencia> findTop30ByOrderByFechaDescIdDesc();
}
