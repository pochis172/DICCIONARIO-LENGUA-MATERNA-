package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.HistorialEditorialPalabra;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Solo lectura y alta: el historial editorial nunca se modifica ni se borra. */
public interface HistorialEditorialPalabraRepository extends JpaRepository<HistorialEditorialPalabra, Long> {

    List<HistorialEditorialPalabra> findByPalabraIdOrderByFechaAscIdAsc(Long palabraId);

    List<HistorialEditorialPalabra> findTop20ByOrderByFechaDescIdDesc();
}
