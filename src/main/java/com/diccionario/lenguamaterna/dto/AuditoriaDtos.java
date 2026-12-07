package com.diccionario.lenguamaterna.dto;

import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.CategoriaManual;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Modulo;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Origen;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Resultado;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class AuditoriaDtos {

    private AuditoriaDtos() {
    }

    /** Registro tal como lo ve la interfaz (con etiquetas en espanol). */
    public record RegistroAuditoriaResponse(
            Long id,
            LocalDateTime fecha,
            String origen,
            String origenEtiqueta,
            String fuente,
            String tipoAccion,
            String tipoAccionEtiqueta,
            String modulo,
            String moduloEtiqueta,
            String descripcion,
            String resultado,
            String resultadoEtiqueta,
            Integer codigoHttp,
            String motivo,
            String operacion,
            String entidad,
            String usuarioCorreo,
            String usuarioNombre,
            String usuarioRol,
            String titulo,
            String categoria,
            String categoriaEtiqueta,
            LocalDate fechaEvento,
            String observaciones
    ) {
    }

    public record PaginaAuditoriaResponse(
            List<RegistroAuditoriaResponse> registros,
            long total,
            int pagina,
            int tamano,
            int totalPaginas
    ) {
    }

    /** Cifras calculadas sobre los registros que el rol puede consultar. */
    public record ResumenAuditoriaResponse(
            long registros,
            long usuariosConActividad,
            long exitosos,
            long fallidos,
            long manuales,
            LocalDateTime ultimaActividad,
            boolean alcanceCompleto,
            List<ConteoDia> actividadUltimos7Dias,
            List<ConteoModulo> porModulo
    ) {
    }

    /** Registros por modulo (solo modulos con actividad), de mayor a menor. */
    public record ConteoModulo(String modulo, String etiqueta, long total) {
    }

    /** Registros automaticos de un dia (grafica del panel del administrador). */
    public record ConteoDia(LocalDate fecha, long total) {
    }

    public record Opcion(String valor, String etiqueta) {
    }

    public record OpcionesAuditoriaResponse(
            List<Opcion> tiposAccion,
            List<Opcion> modulos,
            List<Opcion> resultados,
            List<Opcion> origenes,
            List<Opcion> categoriasManuales
    ) {
    }

    public record FiltroAuditoria(
            String usuario,
            String texto,
            TipoAccion tipo,
            Modulo modulo,
            LocalDate desde,
            LocalDate hasta,
            Resultado resultado,
            Origen origen
    ) {
    }

    /** Registro manual: siempre identificado como tal, nunca como accion del sistema. */
    public record RegistroManualRequest(
            @NotBlank(message = "El título es obligatorio")
            @Size(max = 150, message = "El título admite máximo 150 caracteres")
            String titulo,

            @NotBlank(message = "La descripción es obligatoria")
            @Size(max = 1000, message = "La descripción admite máximo 1000 caracteres")
            String descripcion,

            @NotNull(message = "La categoría es obligatoria")
            CategoriaManual categoria,

            @NotNull(message = "La fecha es obligatoria")
            @PastOrPresent(message = "La fecha no puede ser futura")
            LocalDate fecha,

            @Size(max = 2000, message = "Las observaciones admiten máximo 2000 caracteres")
            String observaciones
    ) {
    }
}
