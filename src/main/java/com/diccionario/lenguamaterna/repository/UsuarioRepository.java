package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByCorreoIgnoreCase(String correo);
    boolean existsByCorreoIgnoreCase(String correo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE UPPER(u.rol.nombre) = UPPER(:rol)")
    List<Usuario> findAllByRolNombreForUpdate(@Param("rol") String rol);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE UPPER(u.rol.nombre) = UPPER(:rol) AND u.activo = true")
    List<Usuario> findActiveByRolNombreForUpdate(@Param("rol") String rol);

    @Query("""
            SELECT u FROM Usuario u
            WHERE (:q IS NULL OR LOWER(u.nombre) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(u.correo) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:rol IS NULL OR UPPER(u.rol.nombre) = UPPER(:rol))
              AND (:activo IS NULL OR u.activo = :activo)
            ORDER BY u.nombre ASC
            """)
    List<Usuario> buscarUsuarios(
            @Param("q") String q,
            @Param("rol") String rol,
            @Param("activo") Boolean activo
    );

    long countByActivo(boolean activo);

    long countByRolNombre(String rol);

    // Cuentas vigentes (sin eliminacion logica).
    long countByFechaEliminacionIsNull();

    long countByActivoAndFechaEliminacionIsNull(boolean activo);

    long countByRolNombreAndFechaEliminacionIsNull(String rol);

    java.util.List<Usuario> findAllByOrderByNombreAsc();
}
