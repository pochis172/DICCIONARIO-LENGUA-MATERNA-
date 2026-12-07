package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.Favorito;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface FavoritoRepository extends JpaRepository<Favorito, Long> {
    List<Favorito> findByUsuarioIdOrderByIdDesc(Long usuarioId);
    Optional<Favorito> findByUsuarioIdAndPalabraId(Long usuarioId, Long palabraId);
    boolean existsByUsuarioIdAndPalabraId(Long usuarioId, Long palabraId);
    void deleteByPalabraId(Long palabraId);
    void deleteByUsuarioId(Long usuarioId);

    /** Cuenta solo registros de palabras publicadas, igual que el listado que ve el usuario. */
    @Query("select count(x) from Favorito x where x.usuario.id = :usuarioId and (x.palabra.estadoEditorial is null or x.palabra.estadoEditorial = com.diccionario.lenguamaterna.entity.EstadoEditorial.PUBLICADA)")
    long contarPublicadasDeUsuario(@Param("usuarioId") Long usuarioId);
}
