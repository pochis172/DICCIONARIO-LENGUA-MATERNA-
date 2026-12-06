package com.diccionario.lenguamaterna.dto;

import com.diccionario.lenguamaterna.dto.DictionaryDtos.PalabraResponse;
import com.diccionario.lenguamaterna.dto.PuebloComunidadDtos.PuebloComunidadResponse;
import com.diccionario.lenguamaterna.dto.RelacionTerritorialDtos.RelacionTerritorialResponse;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class FichaPalabraDtos {

    private FichaPalabraDtos() {
    }

    /**
     * Ficha completa de una palabra. Cada bloque es nulo o vacio cuando no
     * existe informacion documentada: el frontend no debe rellenarlo.
     */
    public record FichaPalabraResponse(
        PalabraResponse palabra,
        String informacionCultural,
        String fuenteNombre,
        String fuenteUrl,
        PuebloComunidadResponse pueblo,
        List<String> departamentos,
        List<String> regiones,
        List<RelacionTerritorialResponse> relacionesTerritoriales,
        CatalogoImagenResponse imagen
    ) {
    }

    /** Documentacion editorial de una palabra (EDITOR, ADMINISTRADOR, SUPER_USUARIO). */
    public record DocumentacionPalabraRequest(
        @Size(max = 5000) String informacionCultural,
        @Size(max = 300) String fuenteNombre,
        @Size(max = 1000) String fuenteUrl
    ) {
    }
}
