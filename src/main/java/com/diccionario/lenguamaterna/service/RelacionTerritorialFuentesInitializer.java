package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.entity.RelacionTerritorial;
import com.diccionario.lenguamaterna.repository.RelacionTerritorialRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Completa la fuente documental de relaciones territoriales que existan sin URL
 * de fuente (por ejemplo, creadas por versiones anteriores del catalogo).
 *
 * - Localiza cada relacion por identificadores naturales, nunca por ID fijo.
 * - Solo actua si la relacion no tiene fuente_url: nunca sobrescribe una fuente
 *   registrada o corregida manualmente.
 */
@Component
public class RelacionTerritorialFuentesInitializer {

    private static final Logger log = LoggerFactory.getLogger(RelacionTerritorialFuentesInitializer.class);

    private static final String PREFIJO_OBSERVACION_PROVISIONAL = "Relación inicial documentada";

    private final RelacionTerritorialRepository repository;
    private final RelacionTerritorialCatalogoInitializer catalogoInitializer;

    public RelacionTerritorialFuentesInitializer(
            RelacionTerritorialRepository repository,
            RelacionTerritorialCatalogoInitializer catalogoInitializer) {
        this.repository = repository;
        this.catalogoInitializer = catalogoInitializer;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(40)
    @Transactional
    public void completarFuentes() {
        log.info("FUENTES: {} relaciones territoriales completadas con fuente documental.", completar());
    }

    @Transactional
    public int completar() {
        int completadas = 0;
        for (RelacionTerritorialCatalogoInitializer.RelacionData data
                : RelacionTerritorialCatalogoInitializer.catalogo()) {

            var refs = catalogoInitializer.resolver(data);
            if (refs.isEmpty()) {
                continue;
            }
            var r = refs.get();
            RelacionTerritorial relacion = repository
                .findByDepartamentoIdAndPuebloComunidadIdAndLenguaId(
                    r.departamento().getId(), r.pueblo().getId(), r.lengua().getId())
                .orElse(null);

            if (relacion == null || relacion.getFuenteUrl() != null) {
                continue;
            }

            relacion.setFuenteNombre(data.fuenteNombre());
            relacion.setFuenteUrl(data.fuenteUrl());
            if (relacion.getObservaciones() == null
                    || relacion.getObservaciones().startsWith(PREFIJO_OBSERVACION_PROVISIONAL)) {
                relacion.setObservaciones(data.observaciones());
            }
            repository.save(relacion);
            completadas++;
        }
        return completadas;
    }
}
