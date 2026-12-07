package com.diccionario.lenguamaterna.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class EditorialDtos {

    private EditorialDtos() {
    }

    public record EstadoEditorialResponse(
        Long palabraId,
        String espanol,
        String lengua,
        String categoria,
        String estado,
        String creadoPor,
        LocalDateTime fechaCreacion,
        String modificadoPor,
        LocalDateTime fechaModificacion,
        String revisadoPor,
        LocalDateTime fechaRevision,
        String observacionesRevision
    ) {
    }

    public record RevisionRequest(
        @NotBlank
        @Pattern(regexp = "APROBAR|RECHAZAR", message = "La decision debe ser APROBAR o RECHAZAR")
        String decision,

        @Size(max = 2000)
        String observaciones
    ) {
    }

    public record HistorialEditorialResponse(
        Long id,
        Long palabraId,
        String palabraEspanol,
        String accion,
        String estadoAnterior,
        String estadoNuevo,
        String usuarioCorreo,
        String usuarioRol,
        String observaciones,
        LocalDateTime fecha
    ) {
    }
}
