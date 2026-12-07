package com.diccionario.lenguamaterna.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class RelacionTerritorialDtos {

    private RelacionTerritorialDtos() {
    }

    public record RelacionTerritorialRequest(
        @NotNull Long departamentoId,
        @NotNull Long puebloComunidadId,
        @NotNull Long lenguaId,
        @Size(max = 300) String fuenteNombre,
        @Size(max = 1000) String fuenteUrl,
        @Size(max = 5000) String observaciones
    ) {
    }

    public record RelacionTerritorialResponse(
        Long id,
        Long departamentoId,
        String departamento,
        Long puebloComunidadId,
        String puebloComunidad,
        Long lenguaId,
        String lengua,
        String fuenteNombre,
        String fuenteUrl,
        String observaciones,
        String departamentoCodigoDane,
        String puebloComunidadTipo
    ) {
    }
}
