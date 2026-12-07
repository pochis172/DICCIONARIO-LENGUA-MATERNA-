package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.AuditoriaUsuario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaUsuarioRepository extends JpaRepository<AuditoriaUsuario, Long> {

    java.util.List<AuditoriaUsuario> findTop30ByOrderByFechaDescIdDesc();
}
