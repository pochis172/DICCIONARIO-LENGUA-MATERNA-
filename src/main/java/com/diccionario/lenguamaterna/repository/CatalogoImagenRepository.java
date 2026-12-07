package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.CatalogoImagen;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CatalogoImagenRepository extends JpaRepository<CatalogoImagen, Long> {
    Optional<CatalogoImagen> findByTipoAndEntidadId(String tipo, Long entidadId);
    List<CatalogoImagen> findAllByTipoOrderByNombreEntidadAsc(String tipo);
}