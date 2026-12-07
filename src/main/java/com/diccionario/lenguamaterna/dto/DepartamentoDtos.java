package com.diccionario.lenguamaterna.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class DepartamentoDtos {

    private DepartamentoDtos() {
    }

    public record DepartamentoRequest(
        @NotBlank
        @Size(max = 120)
        String nombre,

        @Size(max = 3000)
        String descripcionGeografica,

        @NotEmpty
        List<Long> regionIds
    ) {
    }

    public record DepartamentoResponse(
        Long id,
        String nombre,
        String descripcionGeografica,
        List<Long> regionIds,
        List<String> regiones,
        String codigoDane,
        String tipoEntidad
    ) {
    }

    /** Region natural de Colombia con el numero de departamentos asociados. */
    public record RegionNaturalResponse(
        Long id,
        String codigo,
        String nombre,
        long totalDepartamentos
    ) {
    }
}
