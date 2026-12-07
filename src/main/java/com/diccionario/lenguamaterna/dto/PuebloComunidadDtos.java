package com.diccionario.lenguamaterna.dto;

import com.diccionario.lenguamaterna.entity.TipoPuebloComunidad;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class PuebloComunidadDtos {

    private PuebloComunidadDtos() {
    }

    public record PuebloComunidadRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 120, message = "El nombre no puede superar 120 caracteres")
            String nombre,

            TipoPuebloComunidad tipo,

            @Size(max = 5000, message = "La descripcion no puede superar 5000 caracteres")
            String descripcionCultural,

            @Size(max = 300, message = "El nombre de la fuente no puede superar 300 caracteres")
            String fuenteNombre,

            @Size(max = 1000, message = "La URL de la fuente no puede superar 1000 caracteres")
            String fuenteUrl,

            @Size(max = 5000, message = "Las observaciones no pueden superar 5000 caracteres")
            String observaciones
    ) {
        /** Compatibilidad con clientes que solo envian el nombre. */
        public PuebloComunidadRequest(String nombre) {
            this(nombre, null, null, null, null, null);
        }
    }

    public record PuebloComunidadResponse(
            Long id,
            String nombre,
            String tipo,
            String tipoDescripcion,
            String descripcionCultural,
            String fuenteNombre,
            String fuenteUrl,
            String observaciones
    ) {
    }
}
