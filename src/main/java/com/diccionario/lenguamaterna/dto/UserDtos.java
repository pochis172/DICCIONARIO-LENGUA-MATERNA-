package com.diccionario.lenguamaterna.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class UserDtos {
    private UserDtos() {}

    public record PerfilRequest(
    @NotBlank
    @Size(max = 100)
    String nombre,

    @NotBlank
    @Email
    @Size(max = 120)
    String correo
) {}
    public record PasswordRequest(@NotBlank @Size(min = 6, max = 100) String actual, @NotBlank @Size(min = 6, max = 100) String nueva) {}

    public record HistorialResponse(Long id, Long palabraId, String palabra, String traduccion, LocalDateTime fecha) {}
    public record FavoritoResponse(Long id, DictionaryDtos.PalabraResponse palabra) {}

    public record SugerenciaRequest(
        @NotBlank @Size(max = 100) String palabraSugerida,
        @NotBlank @Size(max = 150) String posibleTraduccion,
        @NotNull Long lenguaId,
        @Size(max = 255) String descripcion,
        @NotBlank @Size(max = 500) String significado,
        @Size(max = 255) String ejemplo,
        @Size(max = 80) String categoria
    ) {}

    public record SugerenciaResponse(
        Long id,
        Long usuarioId,
        String usuario,
        String palabraSugerida,
        String posibleTraduccion,
        Long lenguaId,
        String lengua,
        String descripcion,
        String significado,
        String ejemplo,
        String categoria,
        String estado,
        LocalDateTime fechaCreacion,
        String motivoRechazo,
        String revisadoPor,
        LocalDateTime fechaRevision
    ) {}

    public record EstadoSugerenciaRequest(
        @NotBlank String estado,
        @Size(max = 100) String palabraSugerida,
        @Size(max = 150) String posibleTraduccion,
        Long lenguaId,
        @Size(max = 500) String significado,
        @Size(max = 255) String ejemplo,
        @Size(max = 80) String categoria,
        @Size(max = 255) String motivoRechazo,
        @Size(max = 100) String puebloComunidad,
        @Positive Long regionId
    ) {}
}
