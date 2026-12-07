package com.diccionario.lenguamaterna.integration;

import com.diccionario.lenguamaterna.dto.AuthDtos.LoginRequest;
import com.diccionario.lenguamaterna.service.AuthService;
import com.diccionario.lenguamaterna.repository.UsuarioRepository;
import com.diccionario.lenguamaterna.repository.AuditoriaUsuarioRepository;
import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UsuariosControllerIntegrationTest {

    private static final String SUPER_USUARIO_CORREO =
            "alexis_superusuario@diccionario.local";
    private static final String ADMINISTRADOR_CORREO =
            "kevin_administrador@diccionario.local";
    private static final String EDITOR_CORREO =
            "vanessa_editor@diccionario.local";
    private static final String USUARIO_CORREO =
            "karen_usuario@diccionario.local";
    private static final String CONTRASENA = "123456";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private AuditoriaUsuarioRepository auditoriaUsuarioRepository;

    @Test
    void soloSuperUsuarioPuedeListarYModificarUsuarios() throws Exception {

        String superUsuarioToken =
                tokenPara(SUPER_USUARIO_CORREO);

        MvcResult creado = mockMvc.perform(
                        post("/api/usuarios")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "nombre": "Cuenta de prueba",
                                          "correo": "gestion.usuarios@test.com",
                                          "contrasena": "Clave123456",
                                          "rol": "USUARIO"
                                        }
                                        """)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contrasena").doesNotExist())
                .andReturn();

        Number usuarioIdNumber = JsonPath.read(
                creado.getResponse().getContentAsString(),
                "$.id"
        );
        long usuarioId = usuarioIdNumber.longValue();

        mockMvc.perform(
                        get("/api/usuarios/{id}", usuarioId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(usuarioId))
                .andExpect(jsonPath("$.contrasena").doesNotExist());

        mockMvc.perform(
                        patch("/api/usuarios/{id}", usuarioId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "nombre": "Cuenta actualizada",
                                          "correo": "gestion.actualizada@test.com"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Cuenta actualizada"))
                .andExpect(jsonPath("$.correo").value("gestion.actualizada@test.com"))
                .andExpect(jsonPath("$.contrasena").doesNotExist());

        for (String correo : List.of(
                ADMINISTRADOR_CORREO,
                EDITOR_CORREO,
                USUARIO_CORREO
        )) {
            String token = tokenPara(correo);

            mockMvc.perform(
                            get("/api/usuarios")
                                    .header(
                                            HttpHeaders.AUTHORIZATION,
                                            bearer(token)
                                    )
                    )
                    .andExpect(status().isForbidden());

            mockMvc.perform(
                            patch("/api/usuarios/{id}/rol", usuarioId)
                                    .header(
                                            HttpHeaders.AUTHORIZATION,
                                            bearer(token)
                                    )
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                                            {"rol":"EDITOR"}
                                            """)
                    )
                    .andExpect(status().isForbidden());

            mockMvc.perform(
                            patch("/api/usuarios/{id}/estado", usuarioId)
                                    .header(
                                            HttpHeaders.AUTHORIZATION,
                                            bearer(token)
                                    )
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                                            {"activo":false}
                                            """)
                    )
                    .andExpect(status().isForbidden());
        }

        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(
                        get("/api/usuarios")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].contrasena").doesNotExist());

        for (String rol : List.of(
                "USUARIO",
                "EDITOR",
                "ADMINISTRADOR",
                "SUPER_USUARIO"
        )) {
            mockMvc.perform(
                            patch("/api/usuarios/{id}/rol", usuarioId)
                                    .header(
                                            HttpHeaders.AUTHORIZATION,
                                            bearer(superUsuarioToken)
                                    )
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"rol\":\"" + rol + "\"}")
                    )
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.rol").value(rol))
                    .andExpect(jsonPath("$.contrasena").doesNotExist());
        }

        assertTrue(auditoriaUsuarioRepository.findAll().stream()
                .anyMatch(a -> a.getUsuario().getId().equals(usuarioId)
                        && "CAMBIO_ROL".equals(a.getAccion())
                        && "USUARIO".equals(a.getRolAnterior())
                        && "EDITOR".equals(a.getRolNuevo())));
    }

    @Test
    void superUsuarioPuedeCrearOtroSuperUsuario() throws Exception {

        mockMvc.perform(
                        post("/api/usuarios")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(tokenPara(SUPER_USUARIO_CORREO))
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "nombre": "Nuevo superusuario",
                                          "correo": "nuevo.super@test.com",
                                          "contrasena": "123456",
                                          "rol": "SUPER_USUARIO"
                                        }
                                        """)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("SUPER_USUARIO"))
                .andExpect(jsonPath("$.contrasena").doesNotExist());
    }

    @Test
    void desactivarCuentaConservaRegistroYRevocaLoginYTokenExistente() throws Exception {
        String superToken = tokenPara(SUPER_USUARIO_CORREO);
        MvcResult created = mockMvc.perform(
                        post("/api/usuarios")
                                .header(HttpHeaders.AUTHORIZATION, bearer(superToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "nombre":"Cuenta desactivable",
                                          "correo":"cuenta.inactiva@test.com",
                                          "contrasena":"123456",
                                          "rol":"USUARIO"
                                        }
                                        """))
                .andExpect(status().isCreated())
                .andReturn();
        long id = JsonPath.<Number>read(created.getResponse().getContentAsString(), "$.id").longValue();
        String userToken = tokenPara("cuenta.inactiva@test.com");

        mockMvc.perform(patch("/api/usuarios/{id}/estado", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(superToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"activo":false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));

        assertTrue(usuarioRepository.findById(id).isPresent());
        assertTrue(auditoriaUsuarioRepository.findAll().stream()
                .anyMatch(a -> a.getUsuario().getId().equals(id)
                        && "DESACTIVACION".equals(a.getAccion())));

        mockMvc.perform(get("/api/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"cuenta.inactiva@test.com","contrasena":"Clave123456"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void filtrosDeUsuarioPermitenBuscarNombreRolYEstado() throws Exception {
        mockMvc.perform(get("/api/usuarios")
                        .param("q", "Alexis")
                        .param("rol", "SUPER_USUARIO")
                        .param("activo", "true")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenPara(SUPER_USUARIO_CORREO))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Alexis"))
                .andExpect(jsonPath("$[0].activo").value(true))
                .andExpect(jsonPath("$[0].fechaRegistro").isNotEmpty())
                .andExpect(jsonPath("$[0].contrasena").doesNotExist());
    }

    @Test
    void superUsuarioPuedeDesactivarUnaCuentaAjenaSinEliminarDatos() throws Exception {

        String superUsuarioToken =
                tokenPara(SUPER_USUARIO_CORREO);
        MvcResult creado = mockMvc.perform(
                        post("/api/usuarios")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "nombre": "Cuenta para eliminar",
                                          "correo": "cuenta.eliminar@test.com",
                                          "contrasena": "123456",
                                          "rol": "USUARIO"
                                        }
                                        """)
                )
                .andExpect(status().isCreated())
                .andReturn();

        Number usuarioIdNumber = JsonPath.read(
                creado.getResponse().getContentAsString(),
                "$.id"
        );
        long usuarioId = usuarioIdNumber.longValue();

        mockMvc.perform(
                        delete("/api/usuarios/{id}", usuarioId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                )
                .andExpect(status().isNoContent());

        var usuarioDesactivado = usuarioRepository.findById(usuarioId).orElseThrow();
        org.junit.jupiter.api.Assertions.assertFalse(usuarioDesactivado.isActivo());

        mockMvc.perform(
                        get("/api/usuarios/{id}", usuarioId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
    }

    @Test
    void protegeLaCuentaActualYRevalidaElRolAnteTokensAntiguos()
            throws Exception {

        String superUsuarioToken =
                tokenPara(SUPER_USUARIO_CORREO);
        Long superUsuarioId = usuarioRepository
                .findByCorreoIgnoreCase(SUPER_USUARIO_CORREO)
                .orElseThrow()
                .getId();

        mockMvc.perform(
                        patch("/api/usuarios/{id}/rol", superUsuarioId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"rol":"ADMINISTRADOR"}
                                        """)
                )
                .andExpect(status().isConflict());

        mockMvc.perform(
                        patch("/api/usuarios/{id}", superUsuarioId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"rol":"ADMINISTRADOR"}
                                        """)
                )
                .andExpect(status().isConflict());

        mockMvc.perform(
                        patch("/api/usuarios/{id}/estado", superUsuarioId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"activo":false}
                                        """)
                )
                .andExpect(status().isConflict());

        MvcResult creado = mockMvc.perform(
                        post("/api/usuarios")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "nombre": "Superusuario temporal",
                                          "correo": "super.temporal@test.com",
                                          "contrasena": "123456",
                                          "rol": "USUARIO"
                                        }
                                        """)
                )
                .andExpect(status().isCreated())
                .andReturn();

        Number nuevoIdNumber = JsonPath.read(
                creado.getResponse().getContentAsString(),
                "$.id"
        );
        long nuevoId = nuevoIdNumber.longValue();

        mockMvc.perform(
                        patch("/api/usuarios/{id}/rol", nuevoId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"rol":"SUPER_USUARIO"}
                                        """)
                )
                .andExpect(status().isOk());

        String tokenAntiguo =
                tokenPara("super.temporal@test.com");

        mockMvc.perform(
                        patch("/api/usuarios/{id}/rol", nuevoId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(superUsuarioToken)
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"rol":"EDITOR"}
                                        """)
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        get("/api/usuarios")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        bearer(tokenAntiguo)
                                )
                )
                .andExpect(status().isForbidden());
    }

    private String tokenPara(String correo) {
        var usuario = authService.login(
                new LoginRequest(correo, CONTRASENA)
        );
        assertNotNull(usuario.token());
        return usuario.token();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
