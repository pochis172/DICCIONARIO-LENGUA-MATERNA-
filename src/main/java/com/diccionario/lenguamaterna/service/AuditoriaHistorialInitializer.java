package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Modulo;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Origen;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Resultado;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion;
import com.diccionario.lenguamaterna.entity.AuditoriaSugerencia;
import com.diccionario.lenguamaterna.entity.AuditoriaUsuario;
import com.diccionario.lenguamaterna.entity.HistorialEditorialPalabra;
import com.diccionario.lenguamaterna.entity.RegistroAuditoria;
import com.diccionario.lenguamaterna.entity.Usuario;
import com.diccionario.lenguamaterna.repository.AuditoriaSugerenciaRepository;
import com.diccionario.lenguamaterna.repository.AuditoriaUsuarioRepository;
import com.diccionario.lenguamaterna.repository.HistorialEditorialPalabraRepository;
import com.diccionario.lenguamaterna.repository.RegistroAuditoriaRepository;
import com.diccionario.lenguamaterna.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Copia unica del historial que el sistema ya habia guardado antes de existir
 * el registro unificado (cambios de cuentas, moderacion de sugerencias y flujo
 * editorial). Solo se ejecuta cuando registro_auditoria esta vacia, no inventa
 * datos: cada fila copiada corresponde a una accion real con su fecha original
 * y queda marcada con la fuente HISTORIAL_ANTERIOR. Las tablas anteriores no
 * se modifican.
 */
@Component
public class AuditoriaHistorialInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaHistorialInitializer.class);

    private final RegistroAuditoriaRepository registroRepository;
    private final AuditoriaUsuarioRepository auditoriaUsuarioRepository;
    private final AuditoriaSugerenciaRepository auditoriaSugerenciaRepository;
    private final HistorialEditorialPalabraRepository historialEditorialRepository;
    private final UsuarioRepository usuarioRepository;

    public AuditoriaHistorialInitializer(
            RegistroAuditoriaRepository registroRepository,
            AuditoriaUsuarioRepository auditoriaUsuarioRepository,
            AuditoriaSugerenciaRepository auditoriaSugerenciaRepository,
            HistorialEditorialPalabraRepository historialEditorialRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.registroRepository = registroRepository;
        this.auditoriaUsuarioRepository = auditoriaUsuarioRepository;
        this.auditoriaSugerenciaRepository = auditoriaSugerenciaRepository;
        this.historialEditorialRepository = historialEditorialRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (registroRepository.count() > 0) {
            return;
        }
        List<RegistroAuditoria> copias = new ArrayList<>();
        auditoriaUsuarioRepository.findAll().forEach(a -> copias.add(desdeCuentas(a)));
        auditoriaSugerenciaRepository.findAll().forEach(a -> copias.add(desdeSugerencias(a)));
        historialEditorialRepository.findAll().forEach(h -> copias.add(desdeEditorial(h)));
        if (copias.isEmpty()) {
            return;
        }
        copias.sort(Comparator.comparing(RegistroAuditoria::getFecha));
        registroRepository.saveAll(copias);
        log.info("Auditoría: se incorporaron {} registros reales del historial anterior.", copias.size());
    }

    private RegistroAuditoria desdeCuentas(AuditoriaUsuario a) {
        TipoAccion tipo = switch (a.getAccion()) {
            case "CREACION" -> TipoAccion.CREACION;
            case "CAMBIO_ROL" -> TipoAccion.CAMBIO_ROL;
            case "ACTIVACION", "DESACTIVACION" -> TipoAccion.CAMBIO_ESTADO_CUENTA;
            default -> TipoAccion.MODIFICACION;
        };
        String objetivo = a.getUsuario() == null ? "una cuenta" : "la cuenta " + a.getUsuario().getCorreo();
        String descripcion = switch (a.getAccion()) {
            case "CREACION" -> "Creación de " + objetivo + (a.getRolNuevo() == null ? "" : " con rol " + a.getRolNuevo());
            case "CAMBIO_ROL" -> "Cambio de rol de " + objetivo + ": " + a.getRolAnterior() + " → " + a.getRolNuevo();
            case "ACTIVACION" -> "Activación de " + objetivo;
            case "DESACTIVACION" -> "Desactivación de " + objetivo;
            default -> "Modificación de " + objetivo;
        };
        RegistroAuditoria r = base(tipo, Modulo.USUARIOS, descripcion, a.getFecha());
        r.setEntidad(a.getUsuario() == null ? null : "ID " + a.getUsuario().getId());
        usuario(r, a.getActor());
        return r;
    }

    private RegistroAuditoria desdeSugerencias(AuditoriaSugerencia a) {
        String nuevo = a.getEstadoNuevo() == null ? "" : a.getEstadoNuevo();
        TipoAccion tipo = nuevo.startsWith("APROB") ? TipoAccion.APROBACION
                : nuevo.startsWith("RECHAZ") ? TipoAccion.RECHAZO : TipoAccion.REVISION;
        String palabra = a.getSugerencia() == null ? null : a.getSugerencia().getPalabraSugerida();
        String descripcion = "Moderación de la sugerencia" + (palabra == null ? "" : " «" + palabra + "»")
                + ": " + a.getEstadoAnterior() + " → " + a.getEstadoNuevo()
                + (a.getMotivoRechazo() == null ? "" : ". Motivo: " + a.getMotivoRechazo());
        RegistroAuditoria r = base(tipo, Modulo.SUGERENCIAS, descripcion, a.getFecha());
        r.setEntidad(a.getSugerencia() == null ? null : "ID " + a.getSugerencia().getId());
        usuario(r, a.getRevisor());
        return r;
    }

    private RegistroAuditoria desdeEditorial(HistorialEditorialPalabra h) {
        String accion = h.getAccion() == null ? "" : h.getAccion();
        TipoAccion tipo = switch (accion) {
            case "CREACION", "CREACION_Y_PUBLICACION" -> TipoAccion.CREACION;
            case "ENVIO_A_REVISION" -> TipoAccion.ENVIO_REVISION;
            case "APROBACION" -> TipoAccion.APROBACION;
            case "RECHAZO" -> TipoAccion.RECHAZO;
            default -> TipoAccion.MODIFICACION;
        };
        Modulo modulo = tipo == TipoAccion.CREACION || tipo == TipoAccion.MODIFICACION
                ? Modulo.PALABRAS : Modulo.FLUJO_EDITORIAL;
        String descripcion = tipo.etiqueta() + " de la palabra"
                + (h.getPalabraEspanol() == null ? "" : " «" + h.getPalabraEspanol() + "»")
                + " (" + (h.getEstadoAnterior() == null ? "—" : h.getEstadoAnterior()) + " → " + h.getEstadoNuevo() + ")"
                + (h.getObservaciones() == null ? "" : ". Observaciones: " + h.getObservaciones());
        RegistroAuditoria r = base(tipo, modulo, descripcion, h.getFecha());
        r.setEntidad("ID " + h.getPalabraId());
        r.setUsuarioCorreo(h.getUsuarioCorreo());
        r.setUsuarioRol(h.getUsuarioRol());
        usuarioRepository.findByCorreoIgnoreCase(h.getUsuarioCorreo()).ifPresent(u -> {
            r.setUsuarioNombre(u.getNombre());
            if (r.getUsuarioRol() == null) {
                r.setUsuarioRol(u.getRol().getNombre());
            }
        });
        return r;
    }

    private static RegistroAuditoria base(TipoAccion tipo, Modulo modulo, String descripcion, java.time.LocalDateTime fecha) {
        RegistroAuditoria r = new RegistroAuditoria();
        r.setOrigen(Origen.AUTOMATICO);
        r.setFuente(RegistroAuditoria.FUENTE_HISTORIAL_ANTERIOR);
        r.setTipoAccion(tipo);
        r.setModulo(modulo);
        r.setDescripcion(AuditoriaService.texto(descripcion, 1000, tipo.etiqueta()));
        // Las tablas anteriores solo guardaban operaciones completadas.
        r.setResultado(Resultado.EXITOSO);
        if (fecha != null) {
            r.setFecha(fecha);
        }
        return r;
    }

    private static void usuario(RegistroAuditoria r, Usuario u) {
        if (u == null) {
            return;
        }
        r.setUsuarioCorreo(u.getCorreo());
        r.setUsuarioNombre(u.getNombre());
        r.setUsuarioRol(u.getRol() == null ? null : u.getRol().getNombre());
    }
}
