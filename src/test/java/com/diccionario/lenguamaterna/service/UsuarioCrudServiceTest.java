
package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.UsuarioCrudDtos.CrearUsuarioRequest;
import com.diccionario.lenguamaterna.dto.UsuarioCrudDtos.UsuarioResponse;
import com.diccionario.lenguamaterna.dto.AsignarRolRequest;
import com.diccionario.lenguamaterna.entity.Rol;
import com.diccionario.lenguamaterna.entity.Usuario;
import com.diccionario.lenguamaterna.entity.AuditoriaUsuario;
import com.diccionario.lenguamaterna.repository.AuditoriaUsuarioRepository;
import com.diccionario.lenguamaterna.repository.RolRepository;
import com.diccionario.lenguamaterna.repository.UsuarioRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioCrudServiceTest {

    private static final String SUPER_USUARIO_CORREO =
            "super@test.com";

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RolRepository rolRepository;

    @Mock
    private AuditoriaUsuarioRepository auditoriaUsuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioCrudService usuarioCrudService;

    // PRUEBA UNITARIA 1
    @Test
    void crear_cuandoDatosValidos_debeGuardarUsuario() {

        CrearUsuarioRequest request =
                new CrearUsuarioRequest(
                        "Daniel",
                        "daniel@gmail.com",
                        "123456",
                        "USUARIO"
                );

        Rol rol = new Rol("USUARIO");
        rol.setId(1L);

        when(usuarioRepository.existsByCorreoIgnoreCase("daniel@gmail.com"))
                .thenReturn(false);

        when(usuarioRepository.findByCorreoIgnoreCase(SUPER_USUARIO_CORREO))
                .thenReturn(Optional.of(usuario(
                        10L,
                        SUPER_USUARIO_CORREO,
                        "SUPER_USUARIO"
                )));

        when(rolRepository.findByNombreIgnoreCase("USUARIO"))
                .thenReturn(Optional.of(rol));

        when(passwordEncoder.encode("123456"))
                .thenReturn("contrasena_cifrada");

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocacion -> {
                    Usuario usuario = invocacion.getArgument(0);
                    usuario.setId(1L);
                    return usuario;
                });

        UsuarioResponse resultado =
                usuarioCrudService.crear(
                        request,
                        SUPER_USUARIO_CORREO
                );

        assertEquals(1L, resultado.id());
        assertEquals("Daniel", resultado.nombre());
        assertEquals("daniel@gmail.com", resultado.correo());
        assertEquals("USUARIO", resultado.rol());

        verify(usuarioRepository).save(any(Usuario.class));
        verify(passwordEncoder).encode("123456");
    }

    // PRUEBA UNITARIA 2
    @Test
    void crear_cuandoCorreoExiste_debeLanzar409() {

        CrearUsuarioRequest request =
                new CrearUsuarioRequest(
                        "Daniel",
                        "daniel@gmail.com",
                        "123456",
                        "USUARIO"
                );

        when(usuarioRepository.existsByCorreoIgnoreCase("daniel@gmail.com"))
                .thenReturn(true);

        when(usuarioRepository.findByCorreoIgnoreCase(SUPER_USUARIO_CORREO))
                .thenReturn(Optional.of(usuario(
                        10L,
                        SUPER_USUARIO_CORREO,
                        "SUPER_USUARIO"
                )));

        ResponseStatusException excepcion =
                assertThrows(
                        ResponseStatusException.class,
                        () -> usuarioCrudService.crear(
                                request,
                                SUPER_USUARIO_CORREO
                        )
                );

        assertEquals(
                HttpStatus.CONFLICT,
                excepcion.getStatusCode()
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verifyNoInteractions(rolRepository, passwordEncoder);
    }

    @Test
    void asignarRol_cuandoSuperUsuarioEsAutorizado_debePermitirPromover() {

        Usuario objetivo = usuario(
                2L,
                "usuario@test.com",
                "USUARIO"
        );
        Usuario actor = usuario(
                1L,
                SUPER_USUARIO_CORREO,
                "SUPER_USUARIO"
        );
        Rol superUsuario = new Rol("SUPER_USUARIO");

        when(usuarioRepository.findByCorreoIgnoreCase(SUPER_USUARIO_CORREO))
                .thenReturn(Optional.of(actor));
        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(objetivo));
        when(rolRepository.findByNombreIgnoreCase("SUPER_USUARIO"))
                .thenReturn(Optional.of(superUsuario));
        when(usuarioRepository.save(objetivo))
                .thenReturn(objetivo);

        UsuarioResponse resultado =
                usuarioCrudService.asignarRol(
                        2L,
                        new AsignarRolRequest("SUPER_USUARIO"),
                        SUPER_USUARIO_CORREO
                );

        assertEquals("SUPER_USUARIO", resultado.rol());
        verify(usuarioRepository).save(objetivo);
    }

    @Test
    void asignarRol_noDebePermitirQueElActorSeDegradeASiMismo() {

        Usuario actor = usuario(
                1L,
                SUPER_USUARIO_CORREO,
                "SUPER_USUARIO"
        );

        when(usuarioRepository.findByCorreoIgnoreCase(SUPER_USUARIO_CORREO))
                .thenReturn(Optional.of(actor));
        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(actor));
        when(rolRepository.findByNombreIgnoreCase("EDITOR"))
                .thenReturn(Optional.of(new Rol("EDITOR")));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> usuarioCrudService.asignarRol(
                                1L,
                                new AsignarRolRequest("EDITOR"),
                                SUPER_USUARIO_CORREO
                        )
                );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(usuarioRepository, never()).save(any(Usuario.class));
        verify(usuarioRepository, never())
                .findAllByRolNombreForUpdate(any());
    }

    @Test
    void asignarRol_noDebeDegradarAlUltimoSuperUsuario() {

        Usuario actor = usuario(
                2L,
                "editor@test.com",
                "SUPER_USUARIO"
        );
        Usuario objetivo = usuario(
                1L,
                "ultimo-super@test.com",
                "SUPER_USUARIO"
        );

        when(usuarioRepository.findByCorreoIgnoreCase("editor@test.com"))
                .thenReturn(Optional.of(actor));
        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(objetivo));
        when(rolRepository.findByNombreIgnoreCase("ADMINISTRADOR"))
                .thenReturn(Optional.of(new Rol("ADMINISTRADOR")));
        when(usuarioRepository.findActiveByRolNombreForUpdate("SUPER_USUARIO"))
                .thenReturn(List.of(objetivo));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> usuarioCrudService.asignarRol(
                                1L,
                                new AsignarRolRequest("ADMINISTRADOR"),
                                "editor@test.com"
                        )
                );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void desactivar_noDebeDesactivarAlUltimoSuperUsuarioActivo() {

        Usuario actor = usuario(
                2L,
                "editor@test.com",
                "SUPER_USUARIO"
        );
        Usuario objetivo = usuario(
                1L,
                "ultimo-super@test.com",
                "SUPER_USUARIO"
        );

        when(usuarioRepository.findByCorreoIgnoreCase("editor@test.com"))
                .thenReturn(Optional.of(actor));
        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(objetivo));
        when(usuarioRepository.findActiveByRolNombreForUpdate("SUPER_USUARIO"))
                .thenReturn(List.of(objetivo));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> usuarioCrudService.desactivar(
                                1L,
                                "editor@test.com"
                        )
                );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(usuarioRepository, never()).delete(any(Usuario.class));
    }

    @Test
    void cambiarEstado_debeConservarDatosYRegistrarAuditoria() {
        Usuario actor = usuario(10L, SUPER_USUARIO_CORREO, "SUPER_USUARIO");
        Usuario objetivo = usuario(11L, "usuario@test.com", "USUARIO");
        when(usuarioRepository.findByCorreoIgnoreCase(SUPER_USUARIO_CORREO))
                .thenReturn(Optional.of(actor));
        when(usuarioRepository.findById(11L)).thenReturn(Optional.of(objetivo));
        when(usuarioRepository.save(objetivo)).thenReturn(objetivo);

        UsuarioResponse response = usuarioCrudService.cambiarEstado(
                11L, false, SUPER_USUARIO_CORREO);

        assertFalse(response.activo());
        assertFalse(objetivo.isActivo());
        verify(usuarioRepository).save(objetivo);
        verify(auditoriaUsuarioRepository).save(argThat(auditoria ->
                "DESACTIVACION".equals(auditoria.getAccion())
                        && Boolean.TRUE.equals(auditoria.getEstadoAnterior())
                        && Boolean.FALSE.equals(auditoria.getEstadoNuevo())
        ));
    }

    private Usuario usuario(
            Long id,
            String correo,
            String nombreRol
    ) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setCorreo(correo);
        usuario.setRol(new Rol(nombreRol));
        return usuario;
    }
}
