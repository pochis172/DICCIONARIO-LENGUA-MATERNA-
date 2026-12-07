package com.diccionario.lenguamaterna.integration;

import com.diccionario.lenguamaterna.dto.AuthDtos.LoginRequest;
import com.diccionario.lenguamaterna.service.AuthService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * «Usuarios y permisos» y «Auditoría del sistema» del SUPER_USUARIO (Alexis):
 * cada operación real sobre cuentas queda en la auditoría con su detalle,
 * las operaciones sin cambios no se registran, la eliminación es lógica y
 * los demás roles siguen sin poder administrar usuarios.
 *
 * Solo se usan cuentas de prueba creadas aquí; las de demostración no se
 * modifican (la transacción de la prueba se revierte al terminar).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UsuariosPermisosSuperUsuarioIntegrationTest {

    private static final String SUPER = "alexis_superusuario@diccionario.local";
    private static final String ADMIN = "kevin_administrador@diccionario.local";
    private static final String EDITOR = "vanessa_editor@diccionario.local";
    private static final String USUARIO = "karen_usuario@diccionario.local";
    private static final String CONTRASENA = "123456";
    private static final String AUDITORIA = "/api/admin/auditoria";

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;

    @Test
    void cadaOperacionSobreUnaCuentaQuedaEnLaAuditoriaConSuDetalle() throws Exception {
        String correo = correoUnico();
        long id = crearCuentaDePrueba(correo, "USUARIO");
        assertEquals(1, cambiosSobre(correo, "CREACION"));

        // Edicion de correo: queda el correo anterior y el nuevo.
        String nuevoCorreo = correoUnico();
        mockMvc.perform(como(SUPER, patch("/api/usuarios/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"" + nuevoCorreo + "\"}")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.correo").value(nuevoCorreo));
        mockMvc.perform(como(SUPER, get(AUDITORIA).param("texto", nuevoCorreo).param("tipo", "MODIFICACION")))
            .andExpect(jsonPath("$.registros[0].descripcion", containsString(correo + " → " + nuevoCorreo)))
            .andExpect(jsonPath("$.registros[0].usuarioCorreo").value(SUPER))
            .andExpect(jsonPath("$.registros[0].usuarioRol").value("SUPER_USUARIO"));

        // Cambio de rol: anterior y nuevo. Repetir el mismo rol no genera registro.
        mockMvc.perform(como(SUPER, patch("/api/usuarios/{id}/rol", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"EDITOR\"}")))
            .andExpect(status().isOk());
        mockMvc.perform(como(SUPER, patch("/api/usuarios/{id}/rol", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"EDITOR\"}")))
            .andExpect(status().isOk());
        assertEquals(1, cambiosSobre(nuevoCorreo, "CAMBIO_ROL"));
        mockMvc.perform(como(SUPER, get(AUDITORIA).param("texto", nuevoCorreo).param("tipo", "CAMBIO_ROL")))
            .andExpect(jsonPath("$.registros[0].descripcion", containsString("USUARIO → EDITOR")));

        // Desactivar, repetir (sin cambio) y reactivar: dos registros reales.
        for (boolean activo : List.of(false, false, true)) {
            mockMvc.perform(como(SUPER, patch("/api/usuarios/{id}/estado", id).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"activo\":" + activo + "}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(activo));
        }
        assertEquals(2, cambiosSobre(nuevoCorreo, "CAMBIO_ESTADO_CUENTA"));

        // Eliminacion logica: registrada con quien la hizo.
        mockMvc.perform(como(SUPER, delete("/api/usuarios/{id}", id))).andExpect(status().isNoContent());
        mockMvc.perform(como(SUPER, get(AUDITORIA).param("texto", nuevoCorreo).param("tipo", "ELIMINACION")))
            .andExpect(jsonPath("$.registros[0].usuarioCorreo").value(SUPER))
            .andExpect(jsonPath("$.registros[0].resultado").value("EXITOSO"))
            .andExpect(jsonPath("$.registros[0].descripcion", containsString("Eliminación lógica")));

        // La auditoria del sistema nunca expone contrasenas ni hashes.
        String auditoria = mockMvc.perform(como(SUPER, get(AUDITORIA).param("modulo", "USUARIOS").param("tamano", "100")))
            .andReturn().getResponse().getContentAsString();
        assertFalse(auditoria.contains("Clave-Prueba-55"));
        assertFalse(auditoria.contains("$2a$"));
    }

    @Test
    void laEliminacionEsLogicaYConservaLaCuenta() throws Exception {
        String correo = correoUnico();
        long id = crearCuentaDePrueba(correo, "EDITOR");

        mockMvc.perform(como(SUPER, delete("/api/usuarios/{id}", id))).andExpect(status().isNoContent());

        mockMvc.perform(como(SUPER, get("/api/usuarios/{id}", id)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.eliminado").value(true))
            .andExpect(jsonPath("$.activo").value(false))
            .andExpect(jsonPath("$.fechaEliminacion").isNotEmpty());
        // No aparece entre las cuentas vigentes, si entre las eliminadas.
        mockMvc.perform(como(SUPER, get("/api/usuarios").param("q", correo)))
            .andExpect(jsonPath("$[*].id", not(hasItem((int) id))));
        mockMvc.perform(como(SUPER, get("/api/usuarios").param("q", correo).param("estado", "ELIMINADO")))
            .andExpect(jsonPath("$[*].id", hasItem((int) id)));
        // Kevin tampoco la ve ni la gestiona.
        mockMvc.perform(como(ADMIN, get("/api/admin/cuentas")))
            .andExpect(jsonPath("$[*].id", not(hasItem((int) id))));

        // Ya no se puede reactivar, editar, cambiar de rol ni volver a eliminar.
        mockMvc.perform(como(SUPER, patch("/api/usuarios/{id}/estado", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"activo\":true}"))).andExpect(status().isConflict());
        mockMvc.perform(como(SUPER, patch("/api/usuarios/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Otro nombre\"}"))).andExpect(status().isConflict());
        mockMvc.perform(como(SUPER, patch("/api/usuarios/{id}/rol", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"USUARIO\"}"))).andExpect(status().isConflict());
        mockMvc.perform(como(SUPER, delete("/api/usuarios/{id}", id))).andExpect(status().isConflict());

        // No puede iniciar sesion.
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"" + correo + "\",\"contrasena\":\"Clave-Prueba-55\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void restriccionesDeSeguridadDeLaAdministracionDeUsuarios() throws Exception {
        long alexis = idDe(SUPER);

        // Alexis no se elimina, no se desactiva ni cambia su propio rol.
        mockMvc.perform(como(SUPER, delete("/api/usuarios/{id}", alexis))).andExpect(status().isConflict());
        mockMvc.perform(como(SUPER, patch("/api/usuarios/{id}/estado", alexis).contentType(MediaType.APPLICATION_JSON)
                .content("{\"activo\":false}"))).andExpect(status().isConflict());
        mockMvc.perform(como(SUPER, patch("/api/usuarios/{id}/rol", alexis).contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"USUARIO\"}"))).andExpect(status().isConflict());

        // Roles administrativos solo para cuentas activas.
        long id = crearCuentaDePrueba(correoUnico(), "USUARIO");
        mockMvc.perform(como(SUPER, patch("/api/usuarios/{id}/estado", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"activo\":false}"))).andExpect(status().isOk());
        for (String rol : List.of("ADMINISTRADOR", "SUPER_USUARIO")) {
            mockMvc.perform(como(SUPER, patch("/api/usuarios/{id}/rol", id).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"rol\":\"" + rol + "\"}"))).andExpect(status().isConflict());
        }
        mockMvc.perform(como(SUPER, patch("/api/usuarios/{id}/rol", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"INVENTADO\"}"))).andExpect(status().isBadRequest());

        // Kevin, Vanessa y Karen no administran usuarios por esta API (403), y queda registrado.
        for (String correo : List.of(ADMIN, EDITOR, USUARIO)) {
            mockMvc.perform(como(correo, get("/api/usuarios"))).andExpect(status().isForbidden());
            mockMvc.perform(como(correo, delete("/api/usuarios/{id}", id))).andExpect(status().isForbidden());
            mockMvc.perform(como(correo, patch("/api/usuarios/{id}/rol", id).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"rol\":\"SUPER_USUARIO\"}"))).andExpect(status().isForbidden());
        }
        mockMvc.perform(como(SUPER, get(AUDITORIA).param("usuario", ADMIN).param("tipo", "ELIMINACION").param("resultado", "FALLIDO")))
            .andExpect(jsonPath("$.registros[0].codigoHttp").value(403));

        // Las respuestas nunca incluyen contrasenas ni hashes.
        String lista = mockMvc.perform(como(SUPER, get("/api/usuarios"))).andReturn().getResponse().getContentAsString();
        assertFalse(lista.contains("contrasena"));
        assertFalse(lista.contains("$2a$"));
    }

    @Test
    void auditoriaDelSistemaOfreceBusquedaYActividadPorModulo() throws Exception {
        String correo = correoUnico();
        crearCuentaDePrueba(correo, "USUARIO");
        mockMvc.perform(como(SUPER, get(AUDITORIA + "/resumen")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.alcanceCompleto").value(true))
            .andExpect(jsonPath("$.porModulo[*].modulo", hasItem("USUARIOS")));
        mockMvc.perform(como(SUPER, get(AUDITORIA).param("texto", correo)))
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.registros[0].tipoAccion").value("CREACION"));
        mockMvc.perform(como(SUPER, get(AUDITORIA).param("texto", "texto-que-no-existe-" + UUID.randomUUID())))
            .andExpect(jsonPath("$.total").value(0));
    }

    // ---------------------------------------------------------------

    private long crearCuentaDePrueba(String correo, String rol) throws Exception {
        String json = mockMvc.perform(como(SUPER, post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Cuenta de prueba\",\"correo\":\"" + correo
                    + "\",\"contrasena\":\"Clave-Prueba-55\",\"rol\":\"" + rol + "\"}")))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private long cambiosSobre(String correo, String tipo) throws Exception {
        String json = mockMvc.perform(como(SUPER, get(AUDITORIA).param("texto", correo).param("tipo", tipo)
                .param("resultado", "EXITOSO")))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.total")).longValue();
    }

    private long idDe(String correo) throws Exception {
        String json = mockMvc.perform(como(SUPER, get("/api/usuarios").param("q", correo)))
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$[0].id")).longValue();
    }

    private static String correoUnico() {
        return "prueba." + UUID.randomUUID().toString().substring(0, 8) + "@test.local";
    }

    private MockHttpServletRequestBuilder como(String correo, MockHttpServletRequestBuilder peticion) {
        return peticion.header(HttpHeaders.AUTHORIZATION,
            "Bearer " + authService.login(new LoginRequest(correo, CONTRASENA)).token());
    }
}
