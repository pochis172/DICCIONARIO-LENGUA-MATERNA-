package com.diccionario.lenguamaterna.config;

import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Modulo;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Resultado;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion;
import com.diccionario.lenguamaterna.security.RolActual;
import com.diccionario.lenguamaterna.service.AuditoriaContexto;
import com.diccionario.lenguamaterna.service.AuditoriaService;
import com.diccionario.lenguamaterna.service.AuditoriaService.Evento;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Modulo.*;
import static com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion.*;

/**
 * Auditoria automatica: al terminar cada peticion a la API registra las
 * operaciones relevantes que el sistema ya ejecuta (creaciones, ediciones,
 * revisiones, cambios de cuentas, cargas, exportaciones, cierre de sesion)
 * con el usuario autenticado, su rol, el modulo, el resultado y el codigo HTTP.
 * Tambien registra los accesos denegados (403) de usuarios autenticados.
 *
 * No lee ni guarda cuerpos de peticion, parametros de consulta, cabeceras ni
 * tokens: solo la plantilla de la ruta y los identificadores de la URL.
 * El inicio de sesion y el registro publico se auditan en AuthController,
 * porque alli aun no hay usuario autenticado.
 */
@Component
public class AuditoriaInterceptor implements HandlerInterceptor {

    record Regla(TipoAccion tipo, Modulo modulo, String descripcion) {
    }

    /** Clave: METODO + plantilla de la ruta, tal como la declara el controlador. */
    private static final Map<String, Regla> REGLAS = new LinkedHashMap<>();

    static {
        regla("POST /api/auth/logout", CIERRE_SESION, AUTENTICACION, "Cierre de sesión");

        regla("POST /api/admin/palabras", CREACION, PALABRAS, "Creación de una palabra");
        regla("PUT /api/admin/palabras/{id}", MODIFICACION, PALABRAS, "Edición de una palabra");
        regla("PATCH /api/admin/palabras/{id}", MODIFICACION, PALABRAS, "Actualización de datos de una palabra");
        regla("DELETE /api/admin/palabras/{id}", ELIMINACION, PALABRAS, "Eliminación de una palabra");
        regla("PATCH /api/admin/palabras/{id}/documentacion", MODIFICACION, PALABRAS, "Documentación de la ficha de una palabra");

        regla("POST /api/editorial/palabras/{id}/enviar-revision", ENVIO_REVISION, FLUJO_EDITORIAL, "Envío de una palabra a revisión");
        regla("POST /api/editorial/palabras/{id}/revision", REVISION, FLUJO_EDITORIAL, "Revisión de una palabra");
        regla("POST /api/editorial/propuestas-territoriales", CREACION, TERRITORIOS, "Registro de una propuesta territorial");
        regla("PATCH /api/editorial/propuestas-territoriales/{id}/revision", REVISION, TERRITORIOS, "Revisión de una propuesta territorial");

        regla("POST /api/admin/traducciones", CREACION, TRADUCCIONES, "Creación de una traducción");
        regla("PUT /api/admin/traducciones/{id}", MODIFICACION, TRADUCCIONES, "Edición de una traducción");
        regla("DELETE /api/admin/traducciones/{id}", ELIMINACION, TRADUCCIONES, "Eliminación de una traducción");

        regla("POST /api/admin/lenguas", CREACION, LENGUAS, "Creación de una lengua");
        regla("PUT /api/admin/lenguas/{id}", MODIFICACION, LENGUAS, "Edición de una lengua");
        regla("PATCH /api/admin/lenguas/{id}", MODIFICACION, LENGUAS, "Actualización de datos de una lengua");
        regla("DELETE /api/admin/lenguas/{id}", ELIMINACION, LENGUAS, "Eliminación de una lengua");

        regla("POST /api/admin/departamentos", CREACION, TERRITORIOS, "Registro de un departamento");
        regla("PUT /api/admin/departamentos/{id}", MODIFICACION, TERRITORIOS, "Edición de un departamento");
        regla("POST /api/admin/pueblos-comunidades", CREACION, TERRITORIOS, "Registro de un pueblo o comunidad");
        regla("PUT /api/admin/pueblos-comunidades/{id}", MODIFICACION, TERRITORIOS, "Edición de un pueblo o comunidad");
        regla("POST /api/admin/relaciones-territoriales", CREACION, TERRITORIOS, "Registro de una relación territorial");

        regla("POST /api/sugerencias", CREACION, SUGERENCIAS, "Envío de una sugerencia");
        regla("PUT /api/sugerencias/{id}", MODIFICACION, SUGERENCIAS, "Edición de una sugerencia");
        regla("DELETE /api/sugerencias/{id}", ELIMINACION, SUGERENCIAS, "Eliminación de una sugerencia");
        regla("PATCH /api/admin/sugerencias/{id}/estado", REVISION, SUGERENCIAS, "Moderación de una sugerencia");

        regla("POST /api/admin/audio/upload", CARGA_ARCHIVO, AUDIOS, "Carga de un audio de pronunciación");
        regla("POST /api/admin/catalogo/imagenes/{tipo}/{entidadId}", CARGA_ARCHIVO, IMAGENES, "Carga de una imagen del catálogo");

        regla("PATCH /api/admin/cuentas/{id}/estado", CAMBIO_ESTADO_CUENTA, USUARIOS, "Cambio de estado de una cuenta");
        regla("PATCH /api/admin/cuentas/{id}/rol", CAMBIO_ROL, USUARIOS, "Cambio de rol de una cuenta");
        regla("POST /api/usuarios", CREACION, USUARIOS, "Creación de una cuenta de usuario");
        regla("PATCH /api/usuarios/{id}", MODIFICACION, USUARIOS, "Edición de una cuenta de usuario");
        regla("PATCH /api/usuarios/{id}/rol", CAMBIO_ROL, USUARIOS, "Cambio de rol de una cuenta");
        regla("PATCH /api/usuarios/{id}/estado", CAMBIO_ESTADO_CUENTA, USUARIOS, "Cambio de estado de una cuenta");
        regla("DELETE /api/usuarios/{id}", ELIMINACION, USUARIOS, "Eliminación de una cuenta de usuario");

        regla("PUT /api/usuario/perfil", MODIFICACION, PERFIL, "Actualización del perfil personal");
        regla("PUT /api/usuario/password", CAMBIO_CONTRASENA, PERFIL, "Cambio de la contraseña propia");

        regla("GET /api/super/respaldos/catalogo", EXPORTACION, RESPALDOS, "Descarga del respaldo del catálogo");
    }

    /** Modulo de una ruta sin regla propia (para los accesos denegados). */
    private static final List<Map.Entry<String, Modulo>> PREFIJOS = List.of(
            Map.entry("/api/admin/auditoria", AUDITORIA),
            Map.entry("/api/admin/cuentas", USUARIOS),
            Map.entry("/api/usuarios", USUARIOS),
            Map.entry("/api/super/respaldos", RESPALDOS),
            Map.entry("/api/super", CONFIGURACION),
            Map.entry("/api/admin/palabras", PALABRAS),
            Map.entry("/api/admin/traducciones", TRADUCCIONES),
            Map.entry("/api/admin/lenguas", LENGUAS),
            Map.entry("/api/admin/departamentos", TERRITORIOS),
            Map.entry("/api/admin/pueblos-comunidades", TERRITORIOS),
            Map.entry("/api/admin/relaciones-territoriales", TERRITORIOS),
            Map.entry("/api/editorial/propuestas-territoriales", TERRITORIOS),
            Map.entry("/api/editorial", FLUJO_EDITORIAL),
            Map.entry("/api/admin/sugerencias", SUGERENCIAS),
            Map.entry("/api/sugerencias", SUGERENCIAS),
            Map.entry("/api/admin/audio", AUDIOS),
            Map.entry("/api/admin/catalogo/imagenes", IMAGENES),
            Map.entry("/api/admin/reportes", REPORTES),
            Map.entry("/api/usuario/palabras", REPORTES),
            Map.entry("/api/usuario", PERFIL),
            Map.entry("/api/auth", AUTENTICACION)
    );

    private static final Map<Integer, String> MOTIVOS = Map.of(
            400, "Datos no válidos.",
            401, "Sesión no válida.",
            403, "No tiene permisos para realizar esta acción.",
            404, "El elemento no existe.",
            405, "Operación no permitida.",
            409, "La operación entra en conflicto con el estado actual.",
            413, "El archivo supera el tamaño permitido.",
            500, "Error interno del servidor."
    );

    private final AuditoriaService auditoriaService;

    public AuditoriaInterceptor(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    private static void regla(String clave, TipoAccion tipo, Modulo modulo, String descripcion) {
        REGLAS.put(clave, new Regla(tipo, modulo, descripcion));
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        if (!(handler instanceof HandlerMethod)) {
            return;
        }
        Object patron = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (patron == null) {
            return;
        }
        String operacion = request.getMethod() + " " + patron;
        int estado = response.getStatus();
        if (ex != null && estado < 400) {
            estado = 500;
        }
        if (estado < 400 && AuditoriaContexto.omitido(request)) {
            return;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String rol = RolActual.de(auth);
        String correo = rol == null ? null : auth.getName();

        Regla regla = REGLAS.get(operacion);
        if (regla == null) {
            // Sin regla: solo interesan los accesos denegados de usuarios autenticados.
            if (estado != 403 || correo == null) {
                return;
            }
            Modulo modulo = moduloDe(String.valueOf(patron));
            regla = new Regla(ACCESO_DENEGADO, modulo, "Intento de acceso sin permiso al módulo " + modulo.etiqueta());
        }

        boolean exito = estado < 400;
        TipoAccion tipo = AuditoriaContexto.tipo(request) != null ? AuditoriaContexto.tipo(request) : regla.tipo();
        String descripcion = AuditoriaContexto.descripcion(request) != null
                ? AuditoriaContexto.descripcion(request) : regla.descripcion();
        String entidad = entidad(request);
        if (entidad != null) {
            descripcion += " (" + entidad + ")";
        }
        String motivo = exito ? null
                : (AuditoriaContexto.motivo(request) != null ? AuditoriaContexto.motivo(request)
                        : MOTIVOS.getOrDefault(estado, "La operación no se completó."));

        auditoriaService.registrar(new Evento(tipo, regla.modulo(), descripcion,
                exito ? Resultado.EXITOSO : Resultado.FALLIDO, estado, motivo, operacion, entidad, correo, rol));
    }

    private static Modulo moduloDe(String ruta) {
        return PREFIJOS.stream()
                .filter(e -> ruta.startsWith(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(GENERAL);
    }

    /** Identificador del elemento afectado, tomado de las variables de la ruta. */
    @SuppressWarnings("unchecked")
    private static String entidad(HttpServletRequest request) {
        Object variables = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (!(variables instanceof Map<?, ?> mapa)) {
            return null;
        }
        Map<String, String> v = (Map<String, String>) mapa;
        if (v.containsKey("entidadId")) {
            return (v.getOrDefault("tipo", "") + " ID " + v.get("entidadId")).trim();
        }
        String id = v.getOrDefault("id", v.get("palabraId"));
        return id == null ? null : "ID " + id;
    }
}
