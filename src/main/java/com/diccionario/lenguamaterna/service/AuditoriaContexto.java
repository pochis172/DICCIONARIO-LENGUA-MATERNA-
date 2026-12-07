package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Datos que un controlador puede anadir a la peticion en curso para que el
 * registro automatico de auditoria sea mas preciso (por ejemplo, distinguir
 * una aprobacion de un rechazo). Solo se guardan textos redactados por el
 * sistema: nunca el cuerpo de la peticion.
 */
public final class AuditoriaContexto {

    private static final String PREFIJO = AuditoriaContexto.class.getName() + ".";
    private static final String TIPO = PREFIJO + "tipo";
    private static final String DESCRIPCION = PREFIJO + "descripcion";
    private static final String MOTIVO = PREFIJO + "motivo";
    private static final String OMITIR = PREFIJO + "omitir";

    private AuditoriaContexto() {
    }

    /** Precisa el tipo de accion y la descripcion del registro automatico. */
    public static void describir(TipoAccion tipo, String descripcion) {
        HttpServletRequest request = actual();
        if (request != null) {
            request.setAttribute(TIPO, tipo);
            request.setAttribute(DESCRIPCION, descripcion);
        }
    }

    /** Motivo mostrado al usuario cuando la operacion falla (lo usa el manejador de errores). */
    public static void motivo(String motivo) {
        HttpServletRequest request = actual();
        if (request != null) {
            request.setAttribute(MOTIVO, motivo);
        }
    }

    /**
     * La peticion termino sin cambiar nada (por ejemplo, asignar el mismo rol):
     * no se registra, para no dejar constancia de acciones que no ocurrieron.
     */
    public static void omitir() {
        HttpServletRequest request = actual();
        if (request != null) {
            request.setAttribute(OMITIR, Boolean.TRUE);
        }
    }

    public static boolean omitido(HttpServletRequest request) {
        return Boolean.TRUE.equals(request.getAttribute(OMITIR));
    }

    public static TipoAccion tipo(HttpServletRequest request) {
        return request.getAttribute(TIPO) instanceof TipoAccion t ? t : null;
    }

    public static String descripcion(HttpServletRequest request) {
        return request.getAttribute(DESCRIPCION) instanceof String s ? s : null;
    }

    public static String motivo(HttpServletRequest request) {
        return request.getAttribute(MOTIVO) instanceof String s ? s : null;
    }

    private static HttpServletRequest actual() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos
                ? atributos.getRequest()
                : null;
    }
}
