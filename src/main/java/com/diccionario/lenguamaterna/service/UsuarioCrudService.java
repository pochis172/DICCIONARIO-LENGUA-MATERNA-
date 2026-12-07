package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.AsignarRolRequest;
import com.diccionario.lenguamaterna.dto.UsuarioCrudDtos.ActualizarUsuarioRequest;
import com.diccionario.lenguamaterna.dto.UsuarioCrudDtos.CrearUsuarioRequest;
import com.diccionario.lenguamaterna.dto.UsuarioCrudDtos.UsuarioResponse;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion;
import com.diccionario.lenguamaterna.entity.Rol;
import com.diccionario.lenguamaterna.entity.Usuario;
import com.diccionario.lenguamaterna.entity.AuditoriaUsuario;
import com.diccionario.lenguamaterna.repository.AuditoriaUsuarioRepository;
import com.diccionario.lenguamaterna.repository.RolRepository;
import com.diccionario.lenguamaterna.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class UsuarioCrudService {

    private static final String ROL_SUPER_USUARIO = "SUPER_USUARIO";
    /** Roles con funciones administrativas: solo se asignan a cuentas activas. */
    private static final Set<String> ROLES_ADMINISTRATIVOS = Set.of("ADMINISTRADOR", ROL_SUPER_USUARIO);
    private static final Set<String> ROLES_PERMITIDOS = Set.of(
            "USUARIO",
            "EDITOR",
            "ADMINISTRADOR",
            ROL_SUPER_USUARIO
    );

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final AuditoriaUsuarioRepository auditoriaUsuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioCrudService(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            AuditoriaUsuarioRepository auditoriaUsuarioRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.auditoriaUsuarioRepository = auditoriaUsuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }


    // =====================================================
    // CREATE
    // SUPER_USUARIO CREA UN USUARIO CON SU ROL
    // =====================================================
    @Transactional
    public UsuarioResponse crear(
            CrearUsuarioRequest request,
            String correoActor
    ) {

        Usuario actor = exigirSuperUsuario(correoActor);

        String correo = request.correo()
                .trim()
                .toLowerCase();

        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un usuario con ese correo."
            );
        }

        String nombreRol = normalizarRol(request.rol());

        Rol rol = rolRepository
                .findByNombreIgnoreCase(nombreRol)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "El rol indicado no existe."
                        )
                );

        Usuario usuario = new Usuario();

        usuario.setNombre(
                request.nombre().trim()
        );

        usuario.setCorreo(
                correo
        );

        usuario.setContrasena(
                passwordEncoder.encode(
                        request.contrasena()
                )
        );

        usuario.setRol(
                rol
        );

        Usuario guardado =
                usuarioRepository.save(usuario);

        registrarAuditoria(
                actor,
                guardado,
                "CREACION",
                null,
                nombreRol,
                null,
                true
        );
        AuditoriaContexto.describir(TipoAccion.CREACION,
                "Creación de la cuenta " + guardado.getCorreo() + " con rol " + nombreRol);

        return convertir(guardado);
    }


    // =====================================================
    // READ - LISTAR TODOS
    // =====================================================
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar(String correoActor) {
        return listar(correoActor, null, null, null);
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar(
            String correoActor,
            String q,
            String rol,
            Boolean activo
    ) {
        return listar(correoActor, q, rol, activo, null);
    }

    /**
     * estado: ACTIVO, INACTIVO o ELIMINADO. Sin estado se listan las cuentas
     * vigentes (activas e inactivas); las eliminadas solo con ELIMINADO.
     */
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar(
            String correoActor,
            String q,
            String rol,
            Boolean activo,
            String estado
    ) {

        exigirSuperUsuario(correoActor);

        String estadoNormalizado = estado == null || estado.isBlank()
                ? null : estado.trim().toUpperCase(Locale.ROOT);
        if (estadoNormalizado != null && !Set.of("ACTIVO", "INACTIVO", "ELIMINADO").contains(estadoNormalizado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado indicado no es válido.");
        }

        return usuarioRepository
                .buscarUsuarios(
                        q == null || q.isBlank() ? null : q.trim(),
                        rol == null || rol.isBlank() ? null : normalizarRol(rol),
                        activo
                )
                .stream()
                .filter(u -> estadoNormalizado == null
                        ? !u.isEliminado()
                        : switch (estadoNormalizado) {
                            case "ELIMINADO" -> u.isEliminado();
                            case "ACTIVO" -> !u.isEliminado() && u.isActivo();
                            default -> !u.isEliminado() && !u.isActivo();
                        })
                .map(this::convertir)
                .toList();
    }


    // =====================================================
    // READ - BUSCAR POR ID
    // =====================================================
    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorId(
            Long id,
            String correoActor
    ) {

        exigirSuperUsuario(correoActor);

        Usuario usuario =
                buscarEntidad(id);

        return convertir(usuario);
    }


    // =====================================================
    // ACTUALIZAR USUARIO PARCIALMENTE
    //
    // Puede modificar:
    // - solo nombre
    // - solo correo
    // - solo rol
    // - dos campos
    // - los tres campos
    // =====================================================
    @Transactional
    public UsuarioResponse actualizar(
            Long id,
            ActualizarUsuarioRequest request,
            String correoActor
    ) {

        Usuario actor =
                exigirSuperUsuario(correoActor);

        Usuario usuario =
                buscarEntidad(id);
        exigirNoEliminado(usuario);

        String rolAnterior = usuario.getRol().getNombre();
        String nombreAnterior = usuario.getNombre();
        String correoAnterior = usuario.getCorreo();

        // Debe enviar mínimo un campo
        if (request.nombre() == null
                && request.correo() == null
                && request.rol() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes enviar al menos un campo para actualizar."
            );
        }


        // =================================================
        // ACTUALIZAR NOMBRE
        // =================================================
        if (request.nombre() != null) {

            String nombreNuevo =
                    request.nombre().trim();

            if (nombreNuevo.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El nombre no puede estar vacío."
                );
            }

            usuario.setNombre(
                    nombreNuevo
            );
        }


        // =================================================
        // ACTUALIZAR CORREO
        // =================================================
        if (request.correo() != null) {

            String correoNuevo =
                    request.correo()
                            .trim()
                            .toLowerCase();

            if (correoNuevo.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "El correo no puede estar vacío."
                );
            }

            if (!usuario
                    .getCorreo()
                    .equalsIgnoreCase(correoNuevo)
                    &&
                    usuarioRepository
                            .existsByCorreoIgnoreCase(correoNuevo)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Ya existe un usuario con ese correo."
                );
            }

            usuario.setCorreo(
                    correoNuevo
            );
        }


        // =================================================
        // ACTUALIZAR ROL
        // =================================================
        if (request.rol() != null) {

            String nombreRol = normalizarRol(request.rol());
            Rol rol = rolRepository
                    .findByNombreIgnoreCase(nombreRol)
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.BAD_REQUEST,
                                    "El rol indicado no existe."
                            )
                    );

            validarCambioRol(actor, usuario, rol);
            usuario.setRol(
                    rol
            );
        }


        Usuario actualizado =
                usuarioRepository.save(usuario);

        registrarCambioRolSiAplica(actor, actualizado, rolAnterior);

        List<String> cambios = new ArrayList<>();
        if (!nombreAnterior.equals(actualizado.getNombre())) {
            cambios.add("nombre actualizado");
        }
        if (!correoAnterior.equalsIgnoreCase(actualizado.getCorreo())) {
            cambios.add("correo " + correoAnterior + " → " + actualizado.getCorreo());
        }
        if (!rolAnterior.equalsIgnoreCase(actualizado.getRol().getNombre())) {
            cambios.add("rol " + rolAnterior + " → " + actualizado.getRol().getNombre());
        }
        if (cambios.isEmpty()) {
            AuditoriaContexto.omitir();
        } else {
            AuditoriaContexto.describir(TipoAccion.MODIFICACION,
                    "Edición de la cuenta " + correoAnterior + ": " + String.join("; ", cambios));
        }

        return convertir(actualizado);
    }


    // =====================================================
    // ASIGNAR O CAMBIAR ROL
    // =====================================================
    @Transactional
    public UsuarioResponse asignarRol(
            Long id,
            AsignarRolRequest request,
            String correoActor
    ) {

        Usuario actor =
                exigirSuperUsuario(correoActor);

        Usuario usuario =
                buscarEntidad(id);
        exigirNoEliminado(usuario);

        String nombreRol = normalizarRol(request.rol());

        Rol rol = rolRepository
                .findByNombreIgnoreCase(nombreRol)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "El rol indicado no existe."
                        )
                );

        validarCambioRol(actor, usuario, rol);
        String rolAnterior = usuario.getRol().getNombre();
        if (rolAnterior.equalsIgnoreCase(rol.getNombre())) {
            AuditoriaContexto.omitir();
            return convertir(usuario);
        }
        usuario.setRol(
                rol
        );

        Usuario actualizado =
                usuarioRepository.save(usuario);

        registrarCambioRolSiAplica(actor, actualizado, rolAnterior);
        AuditoriaContexto.describir(TipoAccion.CAMBIO_ROL,
                "Cambio de rol de la cuenta " + actualizado.getCorreo() + ": " + rolAnterior + " → " + rol.getNombre());

        return convertir(actualizado);
    }


    @Transactional
    public UsuarioResponse cambiarEstado(
            Long id,
            boolean activo,
            String correoActor
    ) {
        Usuario actor = exigirSuperUsuario(correoActor);
        Usuario usuario = buscarEntidad(id);
        exigirNoEliminado(usuario);

        if (usuario.isActivo() == activo) {
            AuditoriaContexto.omitir();
            return convertir(usuario);
        }

        if (!activo && actor.getId().equals(usuario.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puedes desactivar tu propia cuenta de superusuario."
            );
        }

        if (!activo) {
            protegerUltimoSuperUsuario(usuario);
        }

        boolean estadoAnterior = usuario.isActivo();
        usuario.setActivo(activo);
        Usuario actualizado = usuarioRepository.save(usuario);
        registrarAuditoria(
                actor,
                actualizado,
                activo ? "ACTIVACION" : "DESACTIVACION",
                null,
                null,
                estadoAnterior,
                activo
        );
        AuditoriaContexto.describir(TipoAccion.CAMBIO_ESTADO_CUENTA,
                (activo ? "Activación" : "Desactivación") + " de la cuenta " + actualizado.getCorreo());
        return convertir(actualizado);
    }

    /**
     * ELIMINACION LOGICA. La cuenta queda inactiva y marcada como eliminada:
     * no inicia sesion, no se lista ni se reactiva, y su correo sigue
     * reservado. Se conservan sus favoritos, historial, sugerencias, palabras
     * y registros de auditoria (no se rompe ninguna relacion de la base).
     */
    @Transactional
    public void eliminar(
            Long id,
            String correoActor
    ) {
        Usuario actor = exigirSuperUsuario(correoActor);
        Usuario usuario = buscarEntidad(id);
        exigirNoEliminado(usuario);

        if (actor.getId().equals(usuario.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puedes eliminar tu propia cuenta."
            );
        }
        protegerUltimoSuperUsuario(usuario);

        boolean estadoAnterior = usuario.isActivo();
        usuario.setActivo(false);
        usuario.setFechaEliminacion(LocalDateTime.now());
        Usuario eliminado = usuarioRepository.save(usuario);
        registrarAuditoria(
                actor,
                eliminado,
                "ELIMINACION",
                null,
                null,
                estadoAnterior,
                false
        );
        AuditoriaContexto.describir(TipoAccion.ELIMINACION,
                "Eliminación lógica de la cuenta " + eliminado.getCorreo() + " (rol " + eliminado.getRol().getNombre()
                        + "). Se conservan su historial y sus aportes.");
    }

    // DELETE se conserva como alias compatible de desactivación lógica.
    @Transactional
    public void desactivar(
            Long id,
            String correoActor
    ) {
        cambiarEstado(id, false, correoActor);
    }


    private Usuario exigirSuperUsuario(String correoActor) {

        if (correoActor == null || correoActor.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo identificar al usuario autenticado."
            );
        }

        Usuario actor = usuarioRepository
                .findByCorreoIgnoreCase(correoActor)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "El usuario autenticado ya no existe."
                        )
                );

        if (!actor.isActivo()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "La cuenta del usuario autenticado está inactiva."
            );
        }

        if (!ROL_SUPER_USUARIO.equalsIgnoreCase(
                actor.getRol().getNombre()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo un SUPER_USUARIO puede administrar usuarios."
            );
        }

        return actor;
    }


    private String normalizarRol(String rol) {

        String nombreRol = rol == null
                ? ""
                : rol.trim().toUpperCase(Locale.ROOT);

        if (!ROLES_PERMITIDOS.contains(nombreRol)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El rol indicado no es válido."
            );
        }

        return nombreRol;
    }


    private void validarCambioRol(
            Usuario actor,
            Usuario usuario,
            Rol nuevoRol
    ) {

        String rolActual = usuario.getRol().getNombre();

        if (rolActual.equalsIgnoreCase(nuevoRol.getNombre())) {
            return;
        }

        if (actor.getId().equals(usuario.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No puedes cambiar tu propio rol de superusuario."
            );
        }

        if (ROLES_ADMINISTRATIVOS.contains(nuevoRol.getNombre().toUpperCase(Locale.ROOT)) && !usuario.isActivo()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Los roles ADMINISTRADOR y SUPER_USUARIO solo se asignan a cuentas activas."
            );
        }

        if (usuario.isActivo()) {
            protegerUltimoSuperUsuario(usuario);
        }
    }


    private void protegerUltimoSuperUsuario(Usuario usuario) {

        if (!ROL_SUPER_USUARIO.equalsIgnoreCase(
                usuario.getRol().getNombre()
        )) {
            return;
        }

        if (!usuario.isActivo()) {
            return;
        }

        List<Usuario> superUsuarios =
                usuarioRepository.findActiveByRolNombreForUpdate(
                        ROL_SUPER_USUARIO
                );

        if (superUsuarios.size() <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede desactivar ni degradar al último SUPER_USUARIO activo."
            );
        }
    }

    private void registrarCambioRolSiAplica(
            Usuario actor,
            Usuario usuario,
            String rolAnterior
    ) {
        String rolNuevo = usuario.getRol().getNombre();
        if (!rolAnterior.equalsIgnoreCase(rolNuevo)) {
            registrarAuditoria(
                    actor,
                    usuario,
                    "CAMBIO_ROL",
                    rolAnterior,
                    rolNuevo,
                    null,
                    null
            );
        }
    }

    private void registrarAuditoria(
            Usuario actor,
            Usuario usuario,
            String accion,
            String rolAnterior,
            String rolNuevo,
            Boolean estadoAnterior,
            Boolean estadoNuevo
    ) {
        AuditoriaUsuario auditoria = new AuditoriaUsuario();
        auditoria.setActor(actor);
        auditoria.setUsuario(usuario);
        auditoria.setAccion(accion);
        auditoria.setRolAnterior(rolAnterior);
        auditoria.setRolNuevo(rolNuevo);
        auditoria.setEstadoAnterior(estadoAnterior);
        auditoria.setEstadoNuevo(estadoNuevo);
        auditoriaUsuarioRepository.save(auditoria);
    }


    private void exigirNoEliminado(Usuario usuario) {
        if (usuario.isEliminado()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La cuenta fue eliminada y no se puede modificar."
            );
        }
    }


    // =====================================================
    // BUSCAR ENTIDAD USUARIO
    // =====================================================
    private Usuario buscarEntidad(
            Long id
    ) {

        return usuarioRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Usuario " + id + " no encontrado."
                        )
                );
    }


    // =====================================================
    // CONVERTIR A RESPONSE
    // =====================================================
    private UsuarioResponse convertir(
            Usuario usuario
    ) {

        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getRol().getNombre(),
                usuario.isActivo(),
                usuario.getFechaRegistro(),
                usuario.isEliminado(),
                usuario.getFechaEliminacion()
        );
    }
}