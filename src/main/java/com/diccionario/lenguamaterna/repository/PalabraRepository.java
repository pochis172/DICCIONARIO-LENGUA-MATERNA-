package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.Palabra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PalabraRepository extends JpaRepository<Palabra, Long> {

    /** Ultimas palabras publicadas (las anteriores al flujo editorial cuentan como publicadas). */
    @Query("""
        select p from Palabra p
        where (p.estadoEditorial is null or p.estadoEditorial = com.diccionario.lenguamaterna.entity.EstadoEditorial.PUBLICADA)
        order by p.id desc
        limit 12
        """)
    List<Palabra> ultimasPublicadas();

    @Query("select count(p) from Palabra p where (p.estadoEditorial is null or p.estadoEditorial = com.diccionario.lenguamaterna.entity.EstadoEditorial.PUBLICADA)")
    long contarPublicadas();

    List<Palabra> findAllByOrderByEspanolAsc();

    List<Palabra> findByEspanolContainingIgnoreCaseOrderByEspanolAsc(String espanol);

    boolean existsByEspanolIgnoreCaseAndLengua_Id(
            String espanol,
            Long lenguaId
    );

    boolean existsByEspanolIgnoreCaseAndLengua_IdAndIdNot(
            String espanol,
            Long lenguaId,
            Long id
    );

    @Query("""
        select p from Palabra p
        where lower(p.espanol) like lower(concat('%', :q, '%'))
          and (:lenguaId is null or p.lengua.id = :lenguaId)
          and (p.estadoEditorial is null or p.estadoEditorial = com.diccionario.lenguamaterna.entity.EstadoEditorial.PUBLICADA)
        order by case when lower(p.espanol) = lower(:q) then 0 else 1 end, p.espanol
        """)
    List<Palabra> buscar(
            @Param("q") String q,
            @Param("lenguaId") Long lenguaId
    );

    @Query("""
        select p from Palabra p
        where (:q is null or :q = '' or lower(p.espanol) like lower(concat('%', :q, '%')))
          and (:lenguaId is null or p.lengua.id = :lenguaId)
          and (:categoria is null or :categoria = '' or lower(p.categoria) = lower(:categoria))
          and (:puebloComunidad is null or :puebloComunidad = ''
               or lower(p.puebloComunidad) = lower(:puebloComunidad))
          and (:regionId is null or p.region.id = :regionId)
          and (p.estadoEditorial is null or p.estadoEditorial = com.diccionario.lenguamaterna.entity.EstadoEditorial.PUBLICADA)
        order by case when :q is not null and :q <> ''
                      and lower(p.espanol) = lower(:q) then 0 else 1 end,
                 p.espanol
        """)
    List<Palabra> filtrar(
            @Param("q") String q,
            @Param("lenguaId") Long lenguaId,
            @Param("categoria") String categoria,
            @Param("puebloComunidad") String puebloComunidad,
            @Param("regionId") Long regionId
    );

    @Query("""
        select distinct p.puebloComunidad
        from Palabra p
        where p.puebloComunidad is not null and trim(p.puebloComunidad) <> ''
          and (p.estadoEditorial is null or p.estadoEditorial = com.diccionario.lenguamaterna.entity.EstadoEditorial.PUBLICADA)
        order by p.puebloComunidad
        """)
    List<String> listarPueblosComunidad();

    @Query("""
        select distinct p.categoria
        from Palabra p
        where (p.estadoEditorial is null or p.estadoEditorial = com.diccionario.lenguamaterna.entity.EstadoEditorial.PUBLICADA)
        order by p.categoria
        """)
    List<String> listarCategorias();
}