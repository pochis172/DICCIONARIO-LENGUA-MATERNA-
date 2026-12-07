package com.diccionario.lenguamaterna.repository;

import com.diccionario.lenguamaterna.entity.RegistroAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Acceso de solo lectura e insercion. El servicio de auditoria nunca llama a
 * los metodos de borrado; ademas la entidad rechaza actualizaciones y borrados.
 */
public interface RegistroAuditoriaRepository
        extends JpaRepository<RegistroAuditoria, Long>, JpaSpecificationExecutor<RegistroAuditoria> {
}
