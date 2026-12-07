package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.Sugerencia;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SugerenciaRepository
        extends JpaRepository<Sugerencia, Long> {

    List<Sugerencia> findByUsuarioIdOrderByFechaCreacionDesc(
            Long usuarioId
    );

    List<Sugerencia> findAllByOrderByFechaCreacionDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sugerencia s WHERE s.id = :id")
    Optional<Sugerencia> findByIdForUpdate(@Param("id") Long id);

    void deleteByUsuarioId(Long usuarioId);

    long countByEstado(String estado);
}
