package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.entity.PuebloComunidad;
import com.diccionario.lenguamaterna.entity.TipoPuebloComunidad;
import com.diccionario.lenguamaterna.repository.PuebloComunidadRepository;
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
 * Carga idempotente del catalogo de pueblos y comunidades.
 *
 * - Busca por nombre normalizado (sin tildes ni mayusculas) para no duplicar.
 * - Solo completa campos vacios (tipo, descripcion, fuente, observaciones):
 *   nunca sobrescribe datos editados manualmente.
 * - "Palenquero" y "Creole sanandresano" se conservan, pero se clasifican como
 *   COMUNIDAD_LINGUISTICA y no como pueblos indigenas.
 */
@Component
public class PuebloCatalogoInitializer {

    private static final Logger log = LoggerFactory.getLogger(PuebloCatalogoInitializer.class);

    static final String FUENTE_INGA_NOMBRE =
        "Ministerio de Cultura de Colombia - Perfil de lengua Inga (p. 1)";
    static final String FUENTE_INGA_URL =
        "https://mng.mincultura.gov.co/areas/poblaciones/APP-de-lenguas-nativas/Documents/Inga.pdf";

    private static final String NOTA_LENGUA_CRIOLLA =
        "Registro conservado. El nombre corresponde a una lengua criolla y no a un pueblo indígena; "
        + "por eso se clasifica como comunidad lingüística. Pendiente: documentar con una fuente "
        + "verificable el nombre de la comunidad hablante antes de renombrar el registro.";

    private final PuebloComunidadRepository repository;

    public PuebloCatalogoInitializer(PuebloComunidadRepository repository) {
        this.repository = repository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(20)
    @Transactional
    public void cargarPueblos() {
        int[] resumen = sincronizar();
        log.info("CATALOGO DE PUEBLOS: {} creados; {} completados; {} sin cambios.",
            resumen[0], resumen[1], resumen[2]);
    }

    /** @return {creados, completados, sinCambios} */
    @Transactional
    public int[] sincronizar() {
        int creados = 0;
        int completados = 0;
        int sinCambios = 0;

        List<PuebloComunidad> existentes = repository.findAll();

        for (PuebloData data : catalogo()) {
            Optional<PuebloComunidad> encontrado = existentes.stream()
                .filter(p -> CatalogoTexto.mismoNombre(p.getNombre(), data.nombre()))
                .findFirst();

            if (encontrado.isEmpty()) {
                PuebloComunidad nuevo = new PuebloComunidad(data.nombre());
                nuevo.setTipo(data.tipo());
                nuevo.setDescripcionCultural(data.descripcion());
                nuevo.setFuenteNombre(data.fuenteNombre());
                nuevo.setFuenteUrl(data.fuenteUrl());
                nuevo.setObservaciones(data.observaciones());
                existentes.add(repository.save(nuevo));
                creados++;
                continue;
            }

            PuebloComunidad pueblo = encontrado.get();
            boolean cambio = false;
            if (pueblo.getTipo() == null) {
                pueblo.setTipo(data.tipo());
                cambio = true;
            }
            if (pueblo.getDescripcionCultural() == null && data.descripcion() != null) {
                pueblo.setDescripcionCultural(data.descripcion());
                if (pueblo.getFuenteNombre() == null && pueblo.getFuenteUrl() == null) {
                    pueblo.setFuenteNombre(data.fuenteNombre());
                    pueblo.setFuenteUrl(data.fuenteUrl());
                }
                cambio = true;
            }
            if (pueblo.getObservaciones() == null && data.observaciones() != null) {
                pueblo.setObservaciones(data.observaciones());
                cambio = true;
            }
            if (cambio) {
                repository.save(pueblo);
                completados++;
            } else {
                sinCambios++;
            }
        }
        return new int[] {creados, completados, sinCambios};
    }

    static List<PuebloData> catalogo() {
        return List.of(
            new PuebloData("Inga", TipoPuebloComunidad.PUEBLO_INDIGENA,
                "Según el perfil de lengua del Ministerio de Cultura, el pueblo inga se ubica principalmente "
                + "en Nariño, Caquetá, Putumayo (zona que congrega la mayor población) y la Bota Caucana, "
                + "además de zonas urbanas de Colombia y países vecinos; en Colombia son aproximadamente "
                + "36.000 personas. Su lengua, el inga, pertenece a la familia lingüística quechua.",
                FUENTE_INGA_NOMBRE, FUENTE_INGA_URL, null),
            indigena("Kamëntsá"),
            indigena("Siona"),
            indigena("Cofán"),
            indigena("Awá"),
            indigena("Iku (Arhuaco)"),
            indigena("Kogui"),
            indigena("Wiwa"),
            indigena("Kankuamo"),
            indigena("Tukano"),
            indigena("Cubeo"),
            indigena("Desano"),
            indigena("Barasana"),
            indigena("Nukak"),
            indigena("Jiw"),
            indigena("Tikuna"),
            indigena("Uitoto"),
            indigena("Bora"),
            indigena("Yagua"),
            indigena("Koreguaje"),
            indigena("U'wa"),
            indigena("Sikuani"),
            indigena("Sáliba"),
            indigena("Barí"),
            indigena("Achagua"),
            indigena("Piapoco"),
            indigena("Puinave"),
            indigena("Curripaco"),
            indigena("Emberá"),
            indigena("Zenú"),
            new PuebloData("Palenquero", TipoPuebloComunidad.COMUNIDAD_LINGUISTICA,
                null, null, null, NOTA_LENGUA_CRIOLLA),
            new PuebloData("Creole sanandresano", TipoPuebloComunidad.COMUNIDAD_LINGUISTICA,
                null, null, null, NOTA_LENGUA_CRIOLLA)
        );
    }

    private static PuebloData indigena(String nombre) {
        return new PuebloData(nombre, TipoPuebloComunidad.PUEBLO_INDIGENA, null, null, null, null);
    }

    record PuebloData(
        String nombre,
        TipoPuebloComunidad tipo,
        String descripcion,
        String fuenteNombre,
        String fuenteUrl,
        String observaciones
    ) {
    }
}
