package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.AuditoriaDtos.ConteoDia;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.ConteoModulo;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.FiltroAuditoria;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.Opcion;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.OpcionesAuditoriaResponse;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.PaginaAuditoriaResponse;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.RegistroAuditoriaResponse;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.RegistroManualRequest;
import com.diccionario.lenguamaterna.dto.AuditoriaDtos.ResumenAuditoriaResponse;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.CategoriaManual;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Modulo;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Origen;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Resultado;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion;
import com.diccionario.lenguamaterna.entity.RegistroAuditoria;
import com.diccionario.lenguamaterna.entity.Usuario;
import com.diccionario.lenguamaterna.repository.RegistroAuditoriaRepository;
import com.diccionario.lenguamaterna.repository.UsuarioRepository;
import com.diccionario.lenguamaterna.security.RolActual;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Modulo "Auditoria y registros".
 *
 * Alcance por rol (verificado en el backend):
 * - SUPER_USUARIO (Alexis): supervision general, ve todos los registros.
 * - ADMINISTRADOR (Kevin): ve la actividad de USUARIO, EDITOR y ADMINISTRADOR
 *   (y los intentos de acceso de cuentas inexistentes); no ve las acciones de
 *   cuentas SUPER_USUARIO ni los modulos reservados a ese rol (configuracion
 *   critica y respaldos).
 *
 * Nadie puede editar ni borrar registros: este servicio solo inserta y consulta.
 */
@Service
public class AuditoriaService {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaService.class);

    /** Modulos cuya actividad solo consulta el SUPER_USUARIO. */
    private static final Set<Modulo> MODULOS_SOLO_SUPER = EnumSet.of(Modulo.RESPALDOS, Modulo.CONFIGURACION);
    private static final int TAMANO_POR_DEFECTO = 20;
    private static final int TAMANO_MAXIMO = 100;
    private static final Sort ORDEN = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));

    private final RegistroAuditoriaRepository repository;
    private final UsuarioRepository usuarioRepository;
    private final EntityManager entityManager;
    private final TransactionTemplate transaccionPropia;

    public AuditoriaService(
            RegistroAuditoriaRepository repository,
            UsuarioRepository usuarioRepository,
            EntityManager entityManager,
            PlatformTransactionManager transactionManager
    ) {
        this.repository = repository;
        this.usuarioRepository = usuarioRepository;
        this.entityManager = entityManager;
        this.transaccionPropia = new TransactionTemplate(transactionManager);
        this.transaccionPropia.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // =====================================================================
    // REGISTRO AUTOMATICO
    // =====================================================================

    /**
     * Datos de una operacion ejecutada. usuarioRol puede venir vacio: si la
     * cuenta existe se completa con su rol y nombre actuales.
     */
    public record Evento(
            TipoAccion tipo,
            Modulo modulo,
            String descripcion,
            Resultado resultado,
            Integer codigoHttp,
            String motivo,
            String operacion,
            String entidad,
            String usuarioCorreo,
            String usuarioRol
    ) {
    }

    /**
     * Guarda el evento en una transaccion propia: un fallo de la operacion no
     * borra su registro, y un fallo al auditar nunca interrumpe la operacion.
     */
    public void registrar(Evento evento) {
        try {
            transaccionPropia.executeWithoutResult(estado -> repository.save(construir(evento)));
        } catch (RuntimeException ex) {
            log.warn("No se pudo guardar el registro de auditoría ({} {}): {}",
                    evento.tipo(), evento.modulo(), ex.getMessage());
        }
    }

    private RegistroAuditoria construir(Evento e) {
        RegistroAuditoria r = new RegistroAuditoria();
        r.setOrigen(Origen.AUTOMATICO);
        r.setFuente(RegistroAuditoria.FUENTE_SISTEMA);
        r.setTipoAccion(e.tipo());
        r.setModulo(e.modulo() == null ? Modulo.GENERAL : e.modulo());
        r.setDescripcion(texto(e.descripcion(), 1000, e.tipo().etiqueta()));
        r.setResultado(e.resultado());
        r.setCodigoHttp(e.codigoHttp());
        r.setMotivo(e.resultado() == Resultado.FALLIDO ? texto(e.motivo(), 500, null) : null);
        r.setOperacion(texto(e.operacion(), 200, null));
        r.setEntidad(texto(e.entidad(), 80, null));
        asignarUsuario(r, e.usuarioCorreo(), e.usuarioRol());
        return r;
    }

    private void asignarUsuario(RegistroAuditoria r, String correo, String rol) {
        String limpio = texto(correo == null ? null : correo.toLowerCase(Locale.ROOT), 150, null);
        r.setUsuarioCorreo(limpio);
        r.setUsuarioRol(rol);
        if (limpio == null) {
            return;
        }
        usuarioRepository.findByCorreoIgnoreCase(limpio).ifPresent(u -> {
            r.setUsuarioNombre(texto(u.getNombre(), 120, null));
            if (r.getUsuarioRol() == null && u.getRol() != null) {
                r.setUsuarioRol(u.getRol().getNombre());
            }
        });
    }

    // =====================================================================
    // REGISTROS MANUALES
    // =====================================================================

    @Transactional
    public RegistroAuditoriaResponse crearManual(RegistroManualRequest request, String correoActor, String rolActor) {
        exigirRolDeConsulta(rolActor);
        if (request.fecha().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha no puede ser futura.");
        }
        Usuario autor = usuarioRepository.findByCorreoIgnoreCase(correoActor)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión no válida."));

        RegistroAuditoria r = new RegistroAuditoria();
        r.setOrigen(Origen.MANUAL);
        r.setFuente(RegistroAuditoria.FUENTE_MANUAL);
        r.setTipoAccion(TipoAccion.REGISTRO_MANUAL);
        r.setModulo(Modulo.AUDITORIA);
        r.setTitulo(texto(request.titulo(), 150, null));
        r.setDescripcion(texto(request.descripcion(), 1000, null));
        r.setCategoria(request.categoria());
        r.setFechaEvento(request.fecha());
        r.setObservaciones(texto(request.observaciones(), 2000, null));
        r.setUsuarioCorreo(autor.getCorreo().toLowerCase(Locale.ROOT));
        r.setUsuarioNombre(autor.getNombre());
        r.setUsuarioRol(rolActor);
        if (r.getTitulo() == null || r.getDescripcion() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El título y la descripción son obligatorios.");
        }
        return convertir(repository.save(r));
    }

    // =====================================================================
    // CONSULTA
    // =====================================================================

    @Transactional(readOnly = true)
    public PaginaAuditoriaResponse consultar(FiltroAuditoria filtro, Integer pagina, Integer tamano, String rolActor) {
        exigirRolDeConsulta(rolActor);
        if (filtro.desde() != null && filtro.hasta() != null && filtro.hasta().isBefore(filtro.desde())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La fecha final no puede ser anterior a la fecha inicial.");
        }
        int p = pagina == null || pagina < 0 ? 0 : pagina;
        int t = tamano == null || tamano < 1 ? TAMANO_POR_DEFECTO : Math.min(tamano, TAMANO_MAXIMO);
        Page<RegistroAuditoria> resultado = repository.findAll(
                y(alcance(rolActor), filtros(filtro)), PageRequest.of(p, t, ORDEN));
        return new PaginaAuditoriaResponse(
                resultado.getContent().stream().map(this::convertir).toList(),
                resultado.getTotalElements(), p, t, resultado.getTotalPages());
    }

    @Transactional(readOnly = true)
    public RegistroAuditoriaResponse detalle(Long id, String rolActor) {
        exigirRolDeConsulta(rolActor);
        Specification<RegistroAuditoria> porId = (root, query, cb) -> cb.equal(root.get("id"), id);
        // Un registro fuera del alcance del rol responde igual que uno inexistente.
        return repository.findOne(y(alcance(rolActor), porId))
                .map(this::convertir)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro de auditoría no encontrado."));
    }

    @Transactional(readOnly = true)
    public ResumenAuditoriaResponse resumen(String rolActor) {
        exigirRolDeConsulta(rolActor);
        Specification<RegistroAuditoria> alcance = alcance(rolActor);
        long total = repository.count(alcance);
        long exitosos = repository.count(y(alcance, (root, q, cb) -> cb.equal(root.get("resultado"), Resultado.EXITOSO)));
        long fallidos = repository.count(y(alcance, (root, q, cb) -> cb.equal(root.get("resultado"), Resultado.FALLIDO)));
        long manuales = repository.count(y(alcance, (root, q, cb) -> cb.equal(root.get("origen"), Origen.MANUAL)));
        LocalDateTime ultima = repository.findAll(alcance, PageRequest.of(0, 1, ORDEN)).stream()
                .findFirst().map(RegistroAuditoria::getFecha).orElse(null);
        List<ConteoDia> dias = new ArrayList<>();
        LocalDate hoy = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            LocalDate dia = hoy.minusDays(i);
            dias.add(new ConteoDia(dia, repository.count(y(alcance, (root, q, cb) -> cb.and(
                    cb.equal(root.get("origen"), Origen.AUTOMATICO),
                    cb.greaterThanOrEqualTo(root.<LocalDateTime>get("fecha"), dia.atStartOfDay()),
                    cb.lessThan(root.<LocalDateTime>get("fecha"), dia.plusDays(1).atStartOfDay()))))));
        }
        return new ResumenAuditoriaResponse(total, usuariosConActividad(alcance), exitosos, fallidos, manuales,
                ultima, RolActual.SUPER_USUARIO.equals(rolActor), dias, porModulo(alcance));
    }

    /** Cantidad de registros que el rol puede consultar (resumen del panel). */
    @Transactional(readOnly = true)
    public long contarVisibles(String rolActor) {
        return esRolDeConsulta(rolActor) ? repository.count(alcance(rolActor)) : 0;
    }

    public OpcionesAuditoriaResponse opciones(String rolActor) {
        exigirRolDeConsulta(rolActor);
        boolean completo = RolActual.SUPER_USUARIO.equals(rolActor);
        return new OpcionesAuditoriaResponse(
                Arrays.stream(TipoAccion.values()).map(v -> new Opcion(v.name(), v.etiqueta())).toList(),
                Arrays.stream(Modulo.values())
                        .filter(m -> completo || !MODULOS_SOLO_SUPER.contains(m))
                        .map(v -> new Opcion(v.name(), v.etiqueta())).toList(),
                Arrays.stream(Resultado.values()).map(v -> new Opcion(v.name(), v.etiqueta())).toList(),
                Arrays.stream(Origen.values()).map(v -> new Opcion(v.name(), v.etiqueta())).toList(),
                Arrays.stream(CategoriaManual.values()).map(v -> new Opcion(v.name(), v.etiqueta())).toList());
    }

    private List<ConteoModulo> porModulo(Specification<RegistroAuditoria> alcance) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Object[]> query = cb.createQuery(Object[].class);
        Root<RegistroAuditoria> root = query.from(RegistroAuditoria.class);
        query.multiselect(root.get("modulo"), cb.count(root))
                .where(alcance.toPredicate(root, query, cb))
                .groupBy(root.get("modulo"));
        return entityManager.createQuery(query).getResultList().stream()
                .map(fila -> {
                    Modulo modulo = (Modulo) fila[0];
                    return new ConteoModulo(modulo.name(), modulo.etiqueta(), ((Number) fila[1]).longValue());
                })
                .sorted((a, b) -> Long.compare(b.total(), a.total()))
                .toList();
    }

    private long usuariosConActividad(Specification<RegistroAuditoria> alcance) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> query = cb.createQuery(Long.class);
        Root<RegistroAuditoria> root = query.from(RegistroAuditoria.class);
        // Solo cuentas reales (con rol): los intentos con correos inexistentes no cuentan.
        query.select(cb.countDistinct(root.get("usuarioCorreo")))
                .where(cb.and(alcance.toPredicate(root, query, cb),
                        cb.isNotNull(root.get("usuarioCorreo")),
                        cb.isNotNull(root.get("usuarioRol"))));
        Long valor = entityManager.createQuery(query).getSingleResult();
        return valor == null ? 0 : valor;
    }

    // =====================================================================
    // ALCANCE Y FILTROS
    // =====================================================================

    private static boolean esRolDeConsulta(String rol) {
        return RolActual.ADMINISTRADOR.equals(rol) || RolActual.SUPER_USUARIO.equals(rol);
    }

    private static void exigirRolDeConsulta(String rol) {
        if (!esRolDeConsulta(rol)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permisos para consultar la auditoría.");
        }
    }

    private static Specification<RegistroAuditoria> alcance(String rolActor) {
        if (RolActual.SUPER_USUARIO.equals(rolActor)) {
            return (root, query, cb) -> cb.conjunction();
        }
        return (root, query, cb) -> cb.and(
                cb.or(cb.isNull(root.get("usuarioRol")), cb.notEqual(root.get("usuarioRol"), RolActual.SUPER_USUARIO)),
                cb.not(root.get("modulo").in(MODULOS_SOLO_SUPER)));
    }

    private static Specification<RegistroAuditoria> filtros(FiltroAuditoria f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            String usuario = f.usuario() == null ? "" : f.usuario().trim().toLowerCase(Locale.ROOT);
            if (!usuario.isEmpty()) {
                String patron = "%" + usuario.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.<String>get("usuarioCorreo")), patron, '\\'),
                        cb.like(cb.lower(root.<String>get("usuarioNombre")), patron, '\\')));
            }
            String texto = f.texto() == null ? "" : f.texto().trim().toLowerCase(Locale.ROOT);
            if (!texto.isEmpty()) {
                String patron = "%" + texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.<String>get("descripcion")), patron, '\\'),
                        cb.like(cb.lower(root.<String>get("titulo")), patron, '\\'),
                        cb.like(cb.lower(root.<String>get("entidad")), patron, '\\')));
            }
            if (f.tipo() != null) p.add(cb.equal(root.get("tipoAccion"), f.tipo()));
            if (f.modulo() != null) p.add(cb.equal(root.get("modulo"), f.modulo()));
            if (f.resultado() != null) p.add(cb.equal(root.get("resultado"), f.resultado()));
            if (f.origen() != null) p.add(cb.equal(root.get("origen"), f.origen()));
            if (f.desde() != null) p.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("fecha"), f.desde().atStartOfDay()));
            if (f.hasta() != null) p.add(cb.lessThan(root.<LocalDateTime>get("fecha"), f.hasta().plusDays(1).atStartOfDay()));
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    private static Specification<RegistroAuditoria> y(Specification<RegistroAuditoria> a, Specification<RegistroAuditoria> b) {
        return (root, query, cb) -> cb.and(a.toPredicate(root, query, cb), b.toPredicate(root, query, cb));
    }

    // =====================================================================
    // CONVERSION
    // =====================================================================

    private RegistroAuditoriaResponse convertir(RegistroAuditoria r) {
        return new RegistroAuditoriaResponse(
                r.getId(), r.getFecha(),
                r.getOrigen().name(), r.getOrigen().etiqueta(), r.getFuente(),
                r.getTipoAccion().name(), r.getTipoAccion().etiqueta(),
                r.getModulo().name(), r.getModulo().etiqueta(),
                r.getDescripcion(),
                r.getResultado() == null ? null : r.getResultado().name(),
                r.getResultado() == null ? null : r.getResultado().etiqueta(),
                r.getCodigoHttp(), r.getMotivo(), r.getOperacion(), r.getEntidad(),
                r.getUsuarioCorreo(), r.getUsuarioNombre(), r.getUsuarioRol(),
                r.getTitulo(),
                r.getCategoria() == null ? null : r.getCategoria().name(),
                r.getCategoria() == null ? null : r.getCategoria().etiqueta(),
                r.getFechaEvento(), r.getObservaciones());
    }

    /** Recorta, quita caracteres de control y devuelve el valor por defecto si queda vacio. */
    static String texto(String valor, int maximo, String porDefecto) {
        if (valor == null) {
            return porDefecto;
        }
        String limpio = valor.replaceAll("[\\p{Cntrl}&&[^\\n]]", " ").trim();
        if (limpio.isEmpty()) {
            return porDefecto;
        }
        return limpio.length() > maximo ? limpio.substring(0, maximo) : limpio;
    }
}
