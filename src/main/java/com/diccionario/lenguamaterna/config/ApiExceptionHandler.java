package com.diccionario.lenguamaterna.config;

import com.diccionario.lenguamaterna.service.AuditoriaContexto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.AccessDeniedException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    // PARAMETROS CON TIPO INCORRECTO (ej. /catalogo/abc cuando se espera un numero)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> typeMismatch(
            MethodArgumentTypeMismatchException ex
    ) {
        return ResponseEntity.badRequest()
                .body(error("El parámetro '" + ex.getName() + "' tiene un formato no válido."));
    }

    // PARAMETROS O PARTES OBLIGATORIAS AUSENTES
    @ExceptionHandler({
            MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class
    })
    public ResponseEntity<Map<String, Object>> missingParameter(Exception ex) {
        return ResponseEntity.badRequest()
                .body(error("Falta un parámetro obligatorio en la solicitud."));
    }

    // SOLICITUD QUE DEBIA SER MULTIPART Y NO LO ES (ej. subida de audio sin archivo).
    // MaxUploadSizeExceededException es subclase, pero su manejador propio es más
    // específico y sigue respondiendo 413.
    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<Map<String, Object>> multipart(MultipartException ex) {
        return ResponseEntity.badRequest()
                .body(error("La solicitud debe incluir el archivo como formulario multipart."));
    }

    // CUERPO JSON MAL FORMADO O CON VALORES NO PERMITIDOS
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> unreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest()
                .body(error("El cuerpo de la solicitud no es válido."));
    }

    // ARCHIVO DEMASIADO GRANDE
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> tooLarge(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(error("El archivo supera el tamaño máximo permitido."));
    }

    // RUTA O RECURSO INEXISTENTE
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(error("Recurso no encontrado."));
    }

    // METODO HTTP NO PERMITIDO
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> methodNotAllowed(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(error("Método HTTP no permitido para esta ruta."));
    }

    // ERRORES CONTROLADOS DE LA APLICACION
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> responseStatus(
            ResponseStatusException ex
    ) {

        return ResponseEntity
                .status(ex.getStatusCode())
                .body(
                        error(
                                ex.getReason() == null
                                        ? "Error"
                                        : ex.getReason()
                        )
                );
    }


    // ERRORES DE VALIDACION
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(
            MethodArgumentNotValidException ex
    ) {

        String message =
                ex.getBindingResult()
                        .getFieldErrors()
                        .stream()
                        .findFirst()
                        .map(e ->
                                e.getField()
                                        + ": "
                                        + e.getDefaultMessage()
                        )
                        .orElse(
                                "Datos inválidos."
                        );

        return ResponseEntity
                .badRequest()
                .body(
                        error(message)
                );
    }


    // USUARIO AUTENTICADO PERO SIN PERMISOS
    // Ejemplo:
    // EDITOR intentando entrar a una ruta de SUPER_USUARIO
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> accessDenied(
            AccessDeniedException ex
    ) {

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(
                        error(
                                "No tienes permisos para realizar esta accion."
                        )
                );
    }


    // CUALQUIER OTRO ERROR NO CONTROLADO
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> generic(
            Exception ex
    ) {

        // El detalle se registra en el servidor; al cliente no se le exponen
        // mensajes internos (consultas SQL, rutas de archivos, etc.).
        log.error("Error no controlado", ex);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(
                        error(
                                "Ocurrió un error interno. Intenta de nuevo más tarde."
                        )
                );
    }


    // FORMATO COMUN DE LOS ERRORES
    private Map<String, Object> error(
            String message
    ) {

        // El mismo mensaje que ve el usuario queda como motivo en la auditoria.
        AuditoriaContexto.motivo(message);

        Map<String, Object> map =
                new LinkedHashMap<>();

        map.put(
                "timestamp",
                LocalDateTime.now()
        );

        map.put(
                "error",
                message
        );

        return map;
    }
}