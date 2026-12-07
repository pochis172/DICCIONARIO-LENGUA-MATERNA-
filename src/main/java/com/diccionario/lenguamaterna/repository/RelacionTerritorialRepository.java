package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.RelacionTerritorial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RelacionTerritorialRepository
    extends JpaRepository<RelacionTerritorial, Long> {

    boolean existsByDepartamentoIdAndPuebloComunidadIdAndLenguaId(
        Long departamentoId,
        Long puebloComunidadId,
        Long lenguaId
    );

    Optional<RelacionTerritorial> findByDepartamentoIdAndPuebloComunidadIdAndLenguaId(
        Long departamentoId,
        Long puebloComunidadId,
        Long lenguaId
    );

    /**
     * Consulta combinada: cada filtro nulo se ignora.
     * Carga departamento, pueblo y lengua en la misma consulta.
     */
    @Query("""
        select r from RelacionTerritorial r
        join fetch r.departamento d
        join fetch r.puebloComunidad p
        join fetch r.lengua l
        where (:departamentoId is null or d.id = :departamentoId)
          and (:puebloId is null or p.id = :puebloId)
          and (:lenguaId is null or l.id = :lenguaId)
        order by r.id asc
        """)
    List<RelacionTerritorial> filtrar(
        @Param("departamentoId") Long departamentoId,
        @Param("puebloId") Long puebloId,
        @Param("lenguaId") Long lenguaId
    );
}
