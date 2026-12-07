package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.entity.Departamento;
import com.diccionario.lenguamaterna.entity.Lengua;
import com.diccionario.lenguamaterna.entity.PuebloComunidad;
import com.diccionario.lenguamaterna.entity.Region;
import com.diccionario.lenguamaterna.entity.RelacionTerritorial;
import com.diccionario.lenguamaterna.repository.DepartamentoRepository;
import com.diccionario.lenguamaterna.repository.LenguaRepository;
import com.diccionario.lenguamaterna.repository.PuebloComunidadRepository;
import com.diccionario.lenguamaterna.repository.RegionRepository;
import com.diccionario.lenguamaterna.repository.RelacionTerritorialRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Carga idempotente de las relaciones Departamento -> Pueblo -> Lengua.
 *
 * No usa identificadores numericos fijos: el departamento se localiza por su
 * codigo DIVIPOLA y el pueblo y la lengua por nombre normalizado. Si alguno de
 * los registros no existe, la relacion se omite y se deja constancia en el log
 * (la aplicacion no se detiene).
 *
 * Cada relacion lleva la fuente que la respalda, con la pagina verificada.
 */
@Component
public class RelacionTerritorialCatalogoInitializer {

    private static final Logger log = LoggerFactory.getLogger(RelacionTerritorialCatalogoInitializer.class);

    static final String FUENTE_INGA =
        "Ministerio de Cultura de Colombia - Perfil de lengua Inga (p. 1)";
    static final String URL_INGA =
        "https://mng.mincultura.gov.co/areas/poblaciones/APP-de-lenguas-nativas/Documents/Inga.pdf";
    static final String FUENTE_MINGA =
        "Ministerio de Cultura - Biblioteca de Lenguas Vivas de Colombia, Vol. IV, Tomo 2, "
        + "\"La minga por la vida de las lenguas\"";
    static final String URL_MINGA =
        "https://mng.mincultura.gov.co/areas/poblaciones/APP-de-lenguas-nativas/Documents/"
        + "Biblioteca-Lenguas-Vivas-De-Colombia/VOL.%20IV%20-%20TOMO%202%20-%20MINGA%20%28FINAL%29%20%281%29.pdf";

    private final DepartamentoRepository departamentoRepository;
    private final PuebloComunidadRepository puebloRepository;
    private final LenguaRepository lenguaRepository;
    private final RegionRepository regionRepository;
    private final RelacionTerritorialRepository relacionRepository;

    public RelacionTerritorialCatalogoInitializer(
            DepartamentoRepository departamentoRepository,
            PuebloComunidadRepository puebloRepository,
            LenguaRepository lenguaRepository,
            RegionRepository regionRepository,
            RelacionTerritorialRepository relacionRepository) {
        this.departamentoRepository = departamentoRepository;
        this.puebloRepository = puebloRepository;
        this.lenguaRepository = lenguaRepository;
        this.regionRepository = regionRepository;
        this.relacionRepository = relacionRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(30)
    @Transactional
    public void cargarRelacionesIniciales() {
        int[] r = sincronizar();
        log.info("RELACIONES TERRITORIALES: {} creadas; {} ya existentes; {} omitidas por datos faltantes.",
            r[0], r[1], r[2]);
    }

    /** @return {creadas, existentes, omitidas} */
    @Transactional
    public int[] sincronizar() {
        asegurarAwapit();

        int creadas = 0;
        int existentes = 0;
        int omitidas = 0;

        for (RelacionData data : catalogo()) {
            Optional<Referencias> refs = resolver(data);
            if (refs.isEmpty()) {
                omitidas++;
                continue;
            }
            Referencias r = refs.get();
            if (relacionRepository.existsByDepartamentoIdAndPuebloComunidadIdAndLenguaId(
                    r.departamento().getId(), r.pueblo().getId(), r.lengua().getId())) {
                existentes++;
                continue;
            }

            RelacionTerritorial relacion = new RelacionTerritorial();
            relacion.setDepartamento(r.departamento());
            relacion.setPuebloComunidad(r.pueblo());
            relacion.setLengua(r.lengua());
            relacion.setFuenteNombre(data.fuenteNombre());
            relacion.setFuenteUrl(data.fuenteUrl());
            relacion.setObservaciones(data.observaciones());
            relacionRepository.save(relacion);
            creadas++;
        }
        return new int[] {creadas, existentes, omitidas};
    }

    /** Localiza departamento, pueblo y lengua por sus identificadores naturales. */
    public Optional<Referencias> resolver(RelacionData data) {
        Optional<Departamento> departamento = departamentoRepository.findByCodigoDane(data.codigoDane());
        Optional<PuebloComunidad> pueblo = puebloRepository.findAll().stream()
            .filter(p -> CatalogoTexto.mismoNombre(p.getNombre(), data.pueblo()))
            .findFirst();
        Optional<Lengua> lengua = lenguaRepository.findAll().stream()
            .filter(l -> CatalogoTexto.mismoNombre(l.getNombre(), data.lengua()))
            .findFirst();

        if (departamento.isEmpty() || pueblo.isEmpty() || lengua.isEmpty()) {
            log.warn("Relacion territorial omitida (departamento DANE {}, pueblo '{}', lengua '{}'): "
                    + "departamento={}, pueblo={}, lengua={}.",
                data.codigoDane(), data.pueblo(), data.lengua(),
                departamento.isPresent(), pueblo.isPresent(), lengua.isPresent());
            return Optional.empty();
        }
        return Optional.of(new Referencias(departamento.get(), pueblo.get(), lengua.get()));
    }

    private void asegurarAwapit() {
        boolean existe = lenguaRepository.findAll().stream()
            .anyMatch(l -> CatalogoTexto.mismoNombre(l.getNombre(), "Awapit"));
        if (existe) {
            return;
        }
        Optional<Region> pacifica = regionRepository.findByCodigo(
            DepartamentoCatalogoInitializer.RegionNatural.PACIFICA.name());
        if (pacifica.isEmpty()) {
            log.warn("No se creo la lengua Awapit: la region natural Pacifica aun no existe.");
            return;
        }
        Lengua awapit = new Lengua();
        awapit.setNombre("Awapit");
        awapit.setRegion(pacifica.get());
        awapit.setFamiliaLinguistica("Clasificación lingüística en discusión");
        lenguaRepository.save(awapit);
    }

    public static List<RelacionData> catalogo() {
        return List.of(
            new RelacionData("86", "Inga", "Inga", FUENTE_INGA, URL_INGA,
                "El perfil indica que el pueblo inga se ubica principalmente en Putumayo (zona que congrega "
                + "la mayor población) y menciona dialectos hablados en Santiago, Colón, San Andrés, "
                + "Yunguillo, Villagarzón y Mocoa."),
            new RelacionData("86", "Kamëntsá", "Kamëntsá", FUENTE_MINGA + " (p. 63)", URL_MINGA,
                "El documento señala que el kamëntsá se habla en Sibundoy, departamento del Putumayo."),
            new RelacionData("86", "Siona", "Siona", FUENTE_MINGA + " (p. 63)", URL_MINGA,
                "El documento registra hablantes de siona en el Putumayo colombiano y en Ecuador."),
            new RelacionData("86", "Cofán", "A'ingae", FUENTE_MINGA + " (p. 63)", URL_MINGA,
                "El documento indica que el kofán se habla en el departamento del Putumayo. "
                + "En este catálogo la lengua del pueblo Cofán se registra como A'ingae."),
            new RelacionData("52", "Awá", "Awapit", FUENTE_MINGA + " (p. 62-63)", URL_MINGA,
                "El documento indica que la lengua awa o kwaiquer se habla en Nariño (p. 62) y cita al "
                + "pueblo awa entre los pueblos registrados por el DANE en Nariño (p. 63)."),
            new RelacionData("86", "Awá", "Awapit", FUENTE_MINGA + " (p. 63)", URL_MINGA,
                "El documento cita al pueblo awa entre los pueblos registrados por el DANE (censo 2005) en "
                + "Putumayo. La relación con Awapit es una asociación lingüística del pueblo, no una "
                + "afirmación de que todos sus miembros la hablen."),
            new RelacionData("52", "Inga", "Inga", FUENTE_INGA, URL_INGA,
                "El perfil ubica al pueblo inga en Nariño y menciona un dialecto hablado en Aponte (Nariño)."),
            new RelacionData("18", "Inga", "Inga", FUENTE_INGA, URL_INGA,
                "El perfil ubica al pueblo inga en Caquetá. No detalla un dialecto propio en este departamento."),
            new RelacionData("19", "Inga", "Inga", FUENTE_INGA, URL_INGA,
                "El perfil ubica al pueblo inga en la Bota Caucana (Cauca) y menciona un dialecto hablado allí."),
            new RelacionData("52", "Cofán", "A'ingae", FUENTE_MINGA + " (p. 63)", URL_MINGA,
                "El documento cita al pueblo kofán entre los pueblos registrados por el DANE (censo 2005) "
                + "en Nariño. La relación con A'ingae es una asociación lingüística del pueblo.")
        );
    }

    public record RelacionData(
        String codigoDane,
        String pueblo,
        String lengua,
        String fuenteNombre,
        String fuenteUrl,
        String observaciones
    ) {
    }

    public record Referencias(Departamento departamento, PuebloComunidad pueblo, Lengua lengua) {
    }
}
