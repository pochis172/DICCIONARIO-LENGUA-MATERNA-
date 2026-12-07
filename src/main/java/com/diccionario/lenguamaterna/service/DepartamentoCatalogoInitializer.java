package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.entity.Departamento;
import com.diccionario.lenguamaterna.entity.Region;
import com.diccionario.lenguamaterna.repository.DepartamentoRepository;
import com.diccionario.lenguamaterna.repository.RegionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Carga idempotente del catalogo territorial: seis regiones naturales,
 * 32 departamentos y Bogota D. C. como Distrito Capital.
 *
 * Reglas:
 * - Los registros se buscan por identificador natural (codigo de region natural
 *   o codigo DIVIPOLA del DANE) y, si aun no lo tienen, por nombre normalizado.
 * - Nunca se renombra un registro existente.
 * - Las regiones asignadas a un departamento existente NO se sobrescriben:
 *   solo se completan cuando el departamento no tiene ninguna region.
 * - La descripcion geografica solo se completa cuando esta vacia.
 */
@Component
public class DepartamentoCatalogoInitializer {

    private static final Logger log = LoggerFactory.getLogger(DepartamentoCatalogoInitializer.class);

    private final DepartamentoRepository departamentoRepository;
    private final RegionRepository regionRepository;

    public DepartamentoCatalogoInitializer(
        DepartamentoRepository departamentoRepository,
        RegionRepository regionRepository
    ) {
        this.departamentoRepository = departamentoRepository;
        this.regionRepository = regionRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(10)
    @Transactional
    public void cargarCatalogoInicial() {
        Resumen resumen = sincronizar();
        log.info(
            "CATALOGO TERRITORIAL: {} regiones naturales; departamentos creados={}, completados={}, sin cambios={}.",
            resumen.regionesNaturales(), resumen.creados(), resumen.completados(), resumen.sinCambios()
        );
    }

    @Transactional
    public Resumen sincronizar() {
        Map<String, Region> regiones = asegurarRegionesNaturales();

        int creados = 0;
        int completados = 0;
        int sinCambios = 0;

        List<Departamento> existentes = departamentoRepository.findAll();

        for (DepartamentoData data : catalogo()) {
            Departamento departamento = buscarExistente(existentes, data).orElse(null);
            boolean cambio = false;

            if (departamento == null) {
                departamento = new Departamento();
                departamento.setNombre(data.nombre());
                departamento.setDescripcionGeografica(data.descripcion());
                departamento.setCodigoDane(data.codigoDane());
                departamento.setTipoEntidad(data.tipoEntidad());
                departamento.setRegiones(regionesDe(data, regiones));
                departamento = departamentoRepository.save(departamento);
                existentes.add(departamento);
                creados++;
                continue;
            }

            if (departamento.getCodigoDane() == null) {
                departamento.setCodigoDane(data.codigoDane());
                cambio = true;
            }
            if (departamento.getTipoEntidad() == null) {
                departamento.setTipoEntidad(data.tipoEntidad());
                cambio = true;
            }
            if (departamento.getDescripcionGeografica() == null
                && data.descripcion() != null) {
                departamento.setDescripcionGeografica(data.descripcion());
                cambio = true;
            }
            if (departamento.getRegiones() == null || departamento.getRegiones().isEmpty()) {
                departamento.setRegiones(regionesDe(data, regiones));
                cambio = true;
            }

            if (cambio) {
                departamentoRepository.save(departamento);
                completados++;
            } else {
                sinCambios++;
            }
        }

        return new Resumen(regiones.size(), creados, completados, sinCambios);
    }

    /**
     * Garantiza las seis regiones naturales. Si ya existe una region con un nombre
     * equivalente (por ejemplo "Amazónica" o "Región Andina"), se reutiliza y solo
     * se le asigna el codigo natural; no se renombra ni se duplica.
     */
    @Transactional
    public Map<String, Region> asegurarRegionesNaturales() {
        Map<String, Region> resultado = new LinkedHashMap<>();
        List<Region> todas = regionRepository.findAll();

        for (RegionNatural natural : RegionNatural.values()) {
            Region region = regionRepository.findByCodigo(natural.name()).orElse(null);

            if (region == null) {
                region = buscarRegionPorAlias(todas, natural).orElse(null);
                if (region != null) {
                    region.setCodigo(natural.name());
                    region = regionRepository.save(region);
                }
            }

            if (region == null) {
                region = new Region(natural.nombre);
                region.setCodigo(natural.name());
                region = regionRepository.save(region);
                todas.add(region);
            }

            resultado.put(natural.name(), region);
        }
        return resultado;
    }

    private Optional<Region> buscarRegionPorAlias(List<Region> todas, RegionNatural natural) {
        for (String alias : natural.alias) {
            Optional<Region> encontrada = todas.stream()
                .filter(r -> r.getCodigo() == null)
                .filter(r -> CatalogoTexto.mismoNombre(r.getNombre(), alias))
                .findFirst();
            if (encontrada.isPresent()) {
                return encontrada;
            }
        }
        return Optional.empty();
    }

    private Optional<Departamento> buscarExistente(List<Departamento> existentes, DepartamentoData data) {
        Optional<Departamento> porCodigo = existentes.stream()
            .filter(d -> data.codigoDane().equals(d.getCodigoDane()))
            .findFirst();
        if (porCodigo.isPresent()) {
            return porCodigo;
        }
        return existentes.stream()
            .filter(d -> d.getCodigoDane() == null)
            .filter(d -> data.alias().stream().anyMatch(a -> CatalogoTexto.mismoNombre(a, d.getNombre())))
            .findFirst();
    }

    private Set<Region> regionesDe(DepartamentoData data, Map<String, Region> regiones) {
        Set<Region> asignadas = new LinkedHashSet<>();
        for (RegionNatural natural : data.regiones()) {
            asignadas.add(regiones.get(natural.name()));
        }
        return asignadas;
    }

    // =====================================================================
    // DATOS DEL CATALOGO
    // Codigos DIVIPOLA del DANE. Las regiones naturales asignadas son una
    // propuesta inicial editable por EDITOR/ADMINISTRADOR/SUPER_USUARIO; una
    // vez modificadas, este inicializador no las vuelve a cambiar.
    // =====================================================================

    public enum RegionNatural {
        AMAZONIA("Amazonía", "Amazonía", "Amazónica", "Región Amazónica", "Región Amazonía"),
        ANDINA("Andina", "Andina", "Región Andina"),
        CARIBE("Caribe", "Caribe", "Región Caribe"),
        INSULAR("Insular", "Insular", "Región Insular"),
        ORINOQUIA("Orinoquía", "Orinoquía", "Región Orinoquía", "Llanos Orientales"),
        PACIFICA("Pacífica", "Pacífica", "Región Pacífica");

        private final String nombre;
        private final List<String> alias;

        RegionNatural(String nombre, String... alias) {
            this.nombre = nombre;
            this.alias = List.of(alias);
        }

        public String nombre() {
            return nombre;
        }
    }

    static List<DepartamentoData> catalogo() {
        return List.of(
            dep("05", "Antioquia", null, RegionNatural.ANDINA, RegionNatural.CARIBE),
            dep("08", "Atlántico", "Departamento del Caribe colombiano.", RegionNatural.CARIBE),
            new DepartamentoData("11", "Bogotá D. C.", Departamento.TIPO_DISTRITO_CAPITAL,
                "Distrito Capital situado en el altiplano cundiboyacense, región Andina.",
                List.of("Bogotá D. C.", "Bogotá", "Bogotá Distrito Capital"),
                List.of(RegionNatural.ANDINA)),
            dep("13", "Bolívar", "Departamento del norte colombiano, en la región Caribe.", RegionNatural.CARIBE),
            dep("15", "Boyacá", null, RegionNatural.ANDINA),
            dep("17", "Caldas", null, RegionNatural.ANDINA),
            dep("18", "Caquetá", "Departamento del sur del país con territorios amazónicos y zonas de piedemonte.",
                RegionNatural.AMAZONIA, RegionNatural.ANDINA),
            dep("19", "Cauca", null, RegionNatural.ANDINA, RegionNatural.PACIFICA, RegionNatural.AMAZONIA),
            dep("20", "Cesar", "Departamento del norte colombiano, asociado a la región Caribe.", RegionNatural.CARIBE),
            dep("23", "Córdoba", "Departamento del Caribe colombiano.", RegionNatural.CARIBE),
            dep("25", "Cundinamarca", null, RegionNatural.ANDINA),
            dep("27", "Chocó", null, RegionNatural.PACIFICA, RegionNatural.CARIBE),
            dep("41", "Huila", null, RegionNatural.ANDINA),
            dep("44", "La Guajira", null, RegionNatural.CARIBE),
            dep("47", "Magdalena", "Departamento del norte colombiano, en la región Caribe.", RegionNatural.CARIBE),
            dep("50", "Meta", "Departamento con territorios de piedemonte andino y extensas planicies de la Orinoquía.",
                RegionNatural.ANDINA, RegionNatural.ORINOQUIA),
            dep("52", "Nariño", "Departamento del suroccidente colombiano con territorios andinos y de la vertiente pacífica.",
                RegionNatural.ANDINA, RegionNatural.PACIFICA),
            dep("54", "Norte de Santander", "Departamento del nororiente colombiano, en la región andina.", RegionNatural.ANDINA),
            dep("63", "Quindío", null, RegionNatural.ANDINA),
            dep("66", "Risaralda", null, RegionNatural.ANDINA),
            dep("68", "Santander", "Departamento del nororiente colombiano, en la región andina.", RegionNatural.ANDINA),
            dep("70", "Sucre", "Departamento del Caribe colombiano.", RegionNatural.CARIBE),
            dep("73", "Tolima", null, RegionNatural.ANDINA),
            dep("76", "Valle del Cauca", null, RegionNatural.ANDINA, RegionNatural.PACIFICA),
            dep("81", "Arauca", "Departamento del nororiente colombiano con piedemonte y llanuras de la Orinoquía.",
                RegionNatural.ANDINA, RegionNatural.ORINOQUIA),
            dep("85", "Casanare", "Departamento de los Llanos Orientales con zonas de piedemonte y planicies.",
                RegionNatural.ANDINA, RegionNatural.ORINOQUIA),
            dep("86", "Putumayo", "Territorio del suroccidente colombiano con zonas andinas, piedemonte y Amazonía.",
                RegionNatural.ANDINA, RegionNatural.AMAZONIA),
            new DepartamentoData("88", "San Andrés y Providencia", Departamento.TIPO_DEPARTAMENTO,
                "Departamento insular colombiano conformado por territorios del mar Caribe.",
                List.of("San Andrés y Providencia",
                    "Archipiélago de San Andrés, Providencia y Santa Catalina",
                    "San Andrés, Providencia y Santa Catalina"),
                List.of(RegionNatural.INSULAR)),
            dep("91", "Amazonas", "Departamento del extremo sur de Colombia, en la región amazónica.", RegionNatural.AMAZONIA),
            dep("94", "Guainía", "Departamento del oriente colombiano con territorios amazónicos y de transición hacia la Orinoquía.",
                RegionNatural.AMAZONIA, RegionNatural.ORINOQUIA),
            dep("95", "Guaviare", "Departamento de transición entre paisajes amazónicos y de la Orinoquía.",
                RegionNatural.AMAZONIA, RegionNatural.ORINOQUIA),
            dep("97", "Vaupés", "Departamento del oriente suroriental colombiano, en la Amazonía.", RegionNatural.AMAZONIA),
            dep("99", "Vichada", "Departamento de los Llanos Orientales, en la Orinoquía colombiana.", RegionNatural.ORINOQUIA)
        );
    }

    private static DepartamentoData dep(
        String codigo, String nombre, String descripcion, RegionNatural... regiones
    ) {
        return new DepartamentoData(
            codigo, nombre, Departamento.TIPO_DEPARTAMENTO, descripcion,
            List.of(nombre), List.of(regiones)
        );
    }

    record DepartamentoData(
        String codigoDane,
        String nombre,
        String tipoEntidad,
        String descripcion,
        List<String> alias,
        List<RegionNatural> regiones
    ) {
    }

    public record Resumen(int regionesNaturales, int creados, int completados, int sinCambios) {
    }
}
