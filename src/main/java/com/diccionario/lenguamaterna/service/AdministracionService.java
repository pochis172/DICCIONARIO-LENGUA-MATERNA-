package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.UsuarioCrudDtos.UsuarioResponse;
import com.diccionario.lenguamaterna.entity.*;
import com.diccionario.lenguamaterna.repository.*;
import com.diccionario.lenguamaterna.security.RolActual;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Funciones de administracion y supervision:
 *
 * - Cuentas (ADMINISTRADOR limitado / SUPER_USUARIO completo).
 * - Auditoria de solo lectura (ADMINISTRADOR, SUPER_USUARIO).
 * - Resumen del panel segun el rol.
 * - Configuracion del sistema y respaldo del catalogo (solo SUPER_USUARIO).
 *
 * La administracion completa de usuarios (crear, borrar, cualquier rol) sigue
 * en /api/usuarios, reservada a SUPER_USUARIO.
 */
@Service
public class AdministracionService {

    /** Roles que un ADMINISTRADOR puede gestionar y asignar. */
    private static final Set<String> ROLES_GESTIONABLES_ADMIN = Set.of(RolActual.USUARIO, RolActual.EDITOR);

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final AuditoriaUsuarioRepository auditoriaUsuarioRepository;
    private final AuditoriaSugerenciaRepository auditoriaSugerenciaRepository;
    private final EditorialService editorialService;
    private final PalabraRepository palabraRepository;
    private final LenguaRepository lenguaRepository;
    private final PuebloComunidadRepository puebloRepository;
    private final DepartamentoRepository departamentoRepository;
    private final RegionRepository regionRepository;
    private final RelacionTerritorialRepository relacionRepository;
    private final AudioRepository audioRepository;
    private final SugerenciaRepository sugerenciaRepository;
    private final PropuestaTerritorialRepository propuestaRepository;
    private final FavoritoRepository favoritoRepository;
    private final HistorialRepository historialRepository;
    private final TraduccionRepository traduccionRepository;
    private final EjemploRepository ejemploRepository;
    private final long jwtExpirationMs;
    private final String microservicioUrl;
    private final String microservicioToken;
    private final String ddlAuto;

    public AdministracionService(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            AuditoriaUsuarioRepository auditoriaUsuarioRepository,
            AuditoriaSugerenciaRepository auditoriaSugerenciaRepository,
            EditorialService editorialService,
            PalabraRepository palabraRepository,
            LenguaRepository lenguaRepository,
            PuebloComunidadRepository puebloRepository,
            DepartamentoRepository departamentoRepository,
            RegionRepository regionRepository,
            RelacionTerritorialRepository relacionRepository,
            AudioRepository audioRepository,
            SugerenciaRepository sugerenciaRepository,
            PropuestaTerritorialRepository propuestaRepository,
            FavoritoRepository favoritoRepository,
            HistorialRepository historialRepository,
            TraduccionRepository traduccionRepository,
            EjemploRepository ejemploRepository,
            @Value("${security.jwt.expiration-ms:3600000}") long jwtExpirationMs,
            @Value("${microservicio.reportes.url:http://localhost:8081}") String microservicioUrl,
            @Value("${microservicio.reportes.token:}") String microservicioToken,
            @Value("${spring.jpa.hibernate.ddl-auto:}") String ddlAuto
    ) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.auditoriaUsuarioRepository = auditoriaUsuarioRepository;
        this.auditoriaSugerenciaRepository = auditoriaSugerenciaRepository;
        this.editorialService = editorialService;
        this.palabraRepository = palabraRepository;
        this.lenguaRepository = lenguaRepository;
        this.puebloRepository = puebloRepository;
        this.departamentoRepository = departamentoRepository;
        this.regionRepository = regionRepository;
        this.relacionRepository = relacionRepository;
        this.audioRepository = audioRepository;
        this.sugerenciaRepository = sugerenciaRepository;
        this.propuestaRepository = propuestaRepository;
        this.favoritoRepository = favoritoRepository;
        this.historialRepository = historialRepository;
        this.traduccionRepository = traduccionRepository;
        this.ejemploRepository = ejemploRepository;
        this.jwtExpirationMs = jwtExpirationMs;
        this.microservicioUrl = microservicioUrl;
        this.microservicioToken = microservicioToken;
        this.ddlAuto = ddlAuto;
    }

    // =====================================================================
    // CUENTAS
    // =====================================================================

    /** ADMINISTRADOR: solo cuentas USUARIO y EDITOR. SUPER_USUARIO: todas. */
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarCuentas(String rolActor) {
        return usuarioRepository.findAllByOrderByNombreAsc().stream()
                .filter(u -> RolActual.SUPER_USUARIO.equals(rolActor)
                        || ROLES_GESTIONABLES_ADMIN.contains(u.getRol().getNombre()))
                .map(this::convertir)
                .toList();
    }

    @Transactional
    public UsuarioResponse cambiarEstadoCuenta(Long id, boolean activo, String correoActor, String rolActor) {
        Usuario actor = actor(correoActor);
        Usuario usuario = cuentaGestionable(id, actor, rolActor);
        if (usuario.isActivo() == activo) {
            return convertir(usuario);
        }
        boolean anterior = usuario.isActivo();
        usuario.setActivo(activo);
        usuarioRepository.save(usuario);
        auditar(actor, usuario, activo ? "ACTIVACION" : "DESACTIVACION", null, null, anterior, activo);
        return convertir(usuario);
    }

    @Transactional
    public UsuarioResponse cambiarRolCuenta(Long id, String nuevoRol, String correoActor, String rolActor) {
        Usuario actor = actor(correoActor);
        Usuario usuario = cuentaGestionable(id, actor, rolActor);
        String rolNormalizado = nuevoRol == null ? "" : nuevoRol.trim().toUpperCase(Locale.ROOT);
        if (!ROLES_GESTIONABLES_ADMIN.contains(rolNormalizado)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Desde este módulo solo se pueden asignar los roles USUARIO o EDITOR. "
                    + "Los roles ADMINISTRADOR y SUPER_USUARIO los gestiona el SUPER_USUARIO.");
        }
        Rol rol = rolRepository.findByNombreIgnoreCase(rolNormalizado)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rol indicado no existe."));
        String anterior = usuario.getRol().getNombre();
        if (anterior.equals(rol.getNombre())) {
            return convertir(usuario);
        }
        usuario.setRol(rol);
        usuarioRepository.save(usuario);
        auditar(actor, usuario, "CAMBIO_ROL", anterior, rol.getNombre(), null, null);
        return convertir(usuario);
    }

    /**
     * Reglas: nadie se gestiona a si mismo desde aqui (evita elevar privilegios
     * propios) y un ADMINISTRADOR solo gestiona cuentas USUARIO o EDITOR.
     */
    private Usuario cuentaGestionable(Long id, Usuario actor, String rolActor) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
        if (usuario.getId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes modificar tu propia cuenta desde este módulo.");
        }
        if (!RolActual.SUPER_USUARIO.equals(rolActor)
                && !ROLES_GESTIONABLES_ADMIN.contains(usuario.getRol().getNombre())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Un ADMINISTRADOR solo puede gestionar cuentas USUARIO o EDITOR.");
        }
        if (RolActual.SUPER_USUARIO.equals(usuario.getRol().getNombre())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Las cuentas SUPER_USUARIO se gestionan desde la administración de usuarios.");
        }
        return usuario;
    }

    private Usuario actor(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión no válida."));
    }

    private void auditar(Usuario actor, Usuario usuario, String accion,
                         String rolAnterior, String rolNuevo, Boolean estadoAnterior, Boolean estadoNuevo) {
        AuditoriaUsuario a = new AuditoriaUsuario();
        a.setActor(actor);
        a.setUsuario(usuario);
        a.setAccion(accion);
        a.setRolAnterior(rolAnterior);
        a.setRolNuevo(rolNuevo);
        a.setEstadoAnterior(estadoAnterior);
        a.setEstadoNuevo(estadoNuevo);
        auditoriaUsuarioRepository.save(a);
    }

    private UsuarioResponse convertir(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getCorreo(), u.getRol().getNombre(),
                u.isActivo(), u.getFechaRegistro());
    }

    // =====================================================================
    // AUDITORIA (solo lectura; no existe operacion de borrado)
    // =====================================================================

    public record RegistroAuditoria(String origen, String accion, String actor, String objetivo,
                                    String detalle, LocalDateTime fecha) {
    }

    @Transactional(readOnly = true)
    public List<RegistroAuditoria> auditoria() {
        List<RegistroAuditoria> registros = new ArrayList<>();
        auditoriaUsuarioRepository.findTop30ByOrderByFechaDescIdDesc().forEach(a -> registros.add(
                new RegistroAuditoria("USUARIOS", a.getAccion(), a.getActor().getCorreo(), a.getUsuario().getCorreo(),
                        detalleUsuario(a), a.getFecha())));
        auditoriaSugerenciaRepository.findTop30ByOrderByFechaDescIdDesc().forEach(a -> registros.add(
                new RegistroAuditoria("SUGERENCIAS", a.getEstadoNuevo(),
                        a.getRevisor() == null ? null : a.getRevisor().getCorreo(),
                        a.getSugerencia() == null ? null : a.getSugerencia().getPalabraSugerida(),
                        (a.getEstadoAnterior() + " → " + a.getEstadoNuevo())
                                + (a.getMotivoRechazo() == null ? "" : " · " + a.getMotivoRechazo()),
                        a.getFecha())));
        editorialService.actividadReciente().forEach(h -> registros.add(
                new RegistroAuditoria("EDITORIAL", h.accion(), h.usuarioCorreo(), h.palabraEspanol(),
                        (h.estadoAnterior() == null ? "—" : h.estadoAnterior()) + " → " + h.estadoNuevo()
                                + (h.observaciones() == null ? "" : " · " + h.observaciones()),
                        h.fecha())));
        registros.sort(Comparator.comparing(RegistroAuditoria::fecha,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return registros.size() > 60 ? registros.subList(0, 60) : registros;
    }

    private String detalleUsuario(AuditoriaUsuario a) {
        if (a.getRolNuevo() != null) {
            return a.getRolAnterior() + " → " + a.getRolNuevo();
        }
        if (a.getEstadoNuevo() != null) {
            return (Boolean.TRUE.equals(a.getEstadoAnterior()) ? "activa" : "inactiva")
                    + " → " + (a.getEstadoNuevo() ? "activa" : "inactiva");
        }
        return null;
    }

    // =====================================================================
    // RESUMEN DEL PANEL (los datos dependen del rol)
    // =====================================================================

    @Transactional(readOnly = true)
    public Map<String, Object> resumen(String correo, String rol) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("rol", rol);
        // Indicadores generales: los mismos cinco valores para los cuatro roles.
        r.put("usuarios", usuarioRepository.count());
        r.put("palabrasPublicadas", palabraRepository.contarPublicadas());
        r.put("lenguas", lenguaRepository.count());
        r.put("pueblosComunidades", puebloRepository.count());
        r.put("departamentos", departamentoRepository.count());
        r.put("regionesNaturales", regionRepository.findByCodigoIsNotNullOrderByNombreAsc().size());

        switch (rol == null ? "" : rol) {
            case RolActual.USUARIO -> {
                Long id = actor(correo).getId();
                r.put("misFavoritos", favoritoRepository.contarPublicadasDeUsuario(id));
                r.put("miHistorial", historialRepository.contarPublicadasDeUsuario(id));
            }
            case RolActual.EDITOR -> {
                r.put("palabrasRegistradas", palabraRepository.count());
                r.put("audiosAsociados", audioRepository.count());
                r.put("misBorradores", editorialService.contar(EstadoEditorial.BORRADOR, correo));
                r.put("misEnRevision", editorialService.contar(EstadoEditorial.EN_REVISION, correo));
                r.put("misRechazadas", editorialService.contar(EstadoEditorial.RECHAZADA, correo));
                r.put("misPropuestasPendientes", propuestaRepository.countByEstadoAndPropuestoPorIgnoreCase("PENDIENTE", correo));
            }
            case RolActual.ADMINISTRADOR, RolActual.SUPER_USUARIO -> {
                r.put("cuentasInactivas", usuarioRepository.countByActivo(false));
                r.put("palabrasRegistradas", palabraRepository.count());
                r.put("audiosAsociados", audioRepository.count());
                r.put("relacionesTerritoriales", relacionRepository.count());
                r.put("pendientesRevision", editorialService.contar(EstadoEditorial.EN_REVISION, null));
                r.put("propuestasPendientes", propuestaRepository.countByEstado("PENDIENTE"));
                r.put("sugerenciasPendientes", sugerenciaRepository.countByEstado("PENDIENTE"));
                r.put("registrosAuditoria", auditoriaUsuarioRepository.count() + auditoriaSugerenciaRepository.count());
                if (RolActual.SUPER_USUARIO.equals(rol)) {
                    r.put("administradores", usuarioRepository.countByRolNombre(RolActual.ADMINISTRADOR));
                    r.put("editores", usuarioRepository.countByRolNombre(RolActual.EDITOR));
                    r.put("superusuarios", usuarioRepository.countByRolNombre(RolActual.SUPER_USUARIO));
                }
            }
            default -> {
            }
        }
        return r;
    }

    // =====================================================================
    // SOLO SUPER_USUARIO
    // =====================================================================

    /** Configuracion del sistema sin exponer secretos (solo indica si existen). */
    public Map<String, Object> sistema() {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("jwtExpiracionMinutos", jwtExpirationMs / 60000);
        s.put("microservicioReportesUrl", microservicioUrl);
        s.put("tokenInternoConfigurado", microservicioToken != null && microservicioToken.length() >= 32);
        s.put("esquemaBaseDatos", ddlAuto);
        s.put("versionJava", System.getProperty("java.version"));
        return s;
    }

    /**
     * Respaldo de catalogos y contenido publicado en JSON. Operacion de solo
     * lectura: no modifica ni borra datos.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> exportarCatalogo() {
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("generado", LocalDateTime.now().toString());
        e.put("regiones", regionRepository.findAll().stream().map(r -> mapa(
                "id", r.getId(), "nombre", r.getNombre(), "codigo", r.getCodigo())).toList());
        e.put("departamentos", departamentoRepository.findAllByOrderByNombreAsc().stream().map(d -> mapa(
                "id", d.getId(), "nombre", d.getNombre(), "codigoDane", d.getCodigoDane(),
                "tipoEntidad", d.getTipoEntidad(), "descripcionGeografica", d.getDescripcionGeografica(),
                "regiones", d.getRegiones().stream().map(Region::getNombre).sorted().toList())).toList());
        e.put("pueblosComunidades", puebloRepository.findAllByOrderByNombreAsc().stream().map(p -> mapa(
                "id", p.getId(), "nombre", p.getNombre(), "tipo", p.getTipo() == null ? null : p.getTipo().name(),
                "descripcionCultural", p.getDescripcionCultural(), "fuenteNombre", p.getFuenteNombre(),
                "fuenteUrl", p.getFuenteUrl(), "observaciones", p.getObservaciones())).toList());
        e.put("lenguas", lenguaRepository.findAll().stream().map(l -> mapa(
                "id", l.getId(), "nombre", l.getNombre(), "familiaLinguistica", l.getFamiliaLinguistica(),
                "region", l.getRegion() == null ? null : l.getRegion().getNombre())).toList());
        e.put("relacionesTerritoriales", relacionRepository.filtrar(null, null, null).stream().map(r -> mapa(
                "departamento", r.getDepartamento().getNombre(), "pueblo", r.getPuebloComunidad().getNombre(),
                "lengua", r.getLengua().getNombre(), "fuenteNombre", r.getFuenteNombre(),
                "fuenteUrl", r.getFuenteUrl(), "observaciones", r.getObservaciones())).toList());
        e.put("palabras", palabraRepository.findAllByOrderByEspanolAsc().stream().map(p -> mapa(
                "id", p.getId(), "espanol", p.getEspanol(), "categoria", p.getCategoria(),
                "significado", p.getSignificado(), "lengua", p.getLengua().getNombre(),
                "estado", p.getEstadoEditorial() == null ? "PUBLICADA" : p.getEstadoEditorial().name(),
                "traducciones", traduccionRepository.findByPalabraIdOrderByIdAsc(p.getId()).stream()
                        .map(Traduccion::getTraduccion).toList(),
                "ejemplos", ejemploRepository.findByPalabraIdOrderByIdAsc(p.getId()).stream()
                        .map(Ejemplo::getEjemplo).toList(),
                "fuenteNombre", p.getFuenteNombre(), "fuenteUrl", p.getFuenteUrl())).toList());
        return e;
    }

    private static Map<String, Object> mapa(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
