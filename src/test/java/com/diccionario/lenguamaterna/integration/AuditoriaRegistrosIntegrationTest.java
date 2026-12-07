package com.diccionario.lenguamaterna.integration;

import com.diccionario.lenguamaterna.dto.AuthDtos.LoginRequest;
import com.diccionario.lenguamaterna.entity.RegistroAuditoria;
import com.diccionario.lenguamaterna.entity.Usuario;
import com.diccionario.lenguamaterna.repository.RegistroAuditoriaRepository;
import com.diccionario.lenguamaterna.repository.UsuarioRepository;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Modulo "Auditoria y registros": registro automatico real, filtros, detalle,
 * registros manuales, inmutabilidad y alcance por rol (Kevin / Alexis).
 *
 * Los registros de auditoria se guardan en una transaccion propia (para que
 * un fallo no borre su registro), por eso las comprobaciones se hacen con
 * filtros y diferencias de conteo, no con totales absolutos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuditoriaRegistrosIntegrationTest {

    private static final String SUPER = "alexis_superusuario@diccionario.local";
    private static final String ADMIN = "kevin_administrador@diccionario.local";
    private static final String EDITOR = "vanessa_editor@diccionario.local";
    private static final String USUARIO = "karen_usuario@diccionario.local";
    private static final String CONTRASENA = "123456";
    private static final String URL = "/api/admin/auditoria";

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RegistroAuditoriaRepository registroRepository;

    // ---------------------------------------------------------------
    // PERMISOS
    // ---------------------------------------------------------------

    @Test
    void soloAdministradorYSuperUsuarioConsultanLaAuditoria() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        for (String correo : List.of(ADMIN, SUPER)) {
            mockMvc.perform(como(correo, get(URL))).andExpect(status().isOk())
                .andExpect(jsonPath("$.registros").isArray());
            mockMvc.perform(como(correo, get(URL + "/resumen"))).andExpect(status().isOk());
            mockMvc.perform(como(correo, get(URL + "/opciones"))).andExpect(status().isOk());
        }
        for (String correo : List.of(EDITOR, USUARIO)) {
            mockMvc.perform(como(correo, get(URL))).andExpect(status().isForbidden());
            mockMvc.perform(como(correo, get(URL + "/resumen"))).andExpect(status().isForbidden());
            mockMvc.perform(como(correo, post(URL + "/manuales")
                    .contentType(MediaType.APPLICATION_JSON).content(manual("Intento", LocalDate.now()))))
                .andExpect(status().isForbidden());
        }

        // El intento denegado de Vanessa queda registrado y Kevin puede verlo.
        mockMvc.perform(como(ADMIN, get(URL).param("usuario", EDITOR).param("tipo", "ACCESO_DENEGADO")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.registros[0].modulo").value("AUDITORIA"))
            .andExpect(jsonPath("$.registros[0].resultado").value("FALLIDO"))
            .andExpect(jsonPath("$.registros[0].codigoHttp").value(403))
            .andExpect(jsonPath("$.registros[0].usuarioRol").value("EDITOR"));
    }

    // ---------------------------------------------------------------
    // REGISTRO AUTOMATICO
    // ---------------------------------------------------------------

    @Test
    void lasOperacionesRealesQuedanRegistradasConUsuarioRolModuloYResultado() throws Exception {
        Usuario karen = cuenta(USUARIO);
        Usuario alexis = cuenta(SUPER);
        long antes = total(ADMIN, Map.of("usuario", ADMIN, "tipo", "CAMBIO_ROL"));

        mockMvc.perform(como(ADMIN, patch("/api/admin/cuentas/{id}/rol", karen.getId())
                .contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"EDITOR\"}")))
            .andExpect(status().isOk());
        // Operacion rechazada por permisos: tambien queda registrada, como fallida.
        mockMvc.perform(como(ADMIN, patch("/api/admin/cuentas/{id}/rol", alexis.getId())
                .contentType(MediaType.APPLICATION_JSON).content("{\"rol\":\"USUARIO\"}")))
            .andExpect(status().isForbidden());

        assertEquals(antes + 2, total(ADMIN, Map.of("usuario", ADMIN, "tipo", "CAMBIO_ROL")));

        mockMvc.perform(como(ADMIN, get(URL).param("usuario", ADMIN).param("tipo", "CAMBIO_ROL").param("resultado", "EXITOSO")))
            .andExpect(jsonPath("$.registros[0].origen").value("AUTOMATICO"))
            .andExpect(jsonPath("$.registros[0].modulo").value("USUARIOS"))
            .andExpect(jsonPath("$.registros[0].usuarioRol").value("ADMINISTRADOR"))
            .andExpect(jsonPath("$.registros[0].usuarioNombre").isNotEmpty())
            .andExpect(jsonPath("$.registros[0].codigoHttp").value(200))
            .andExpect(jsonPath("$.registros[0].descripcion", containsString("EDITOR")))
            .andExpect(jsonPath("$.registros[0].entidad").value("ID " + karen.getId()))
            .andExpect(jsonPath("$.registros[0].operacion").value("PATCH /api/admin/cuentas/{id}/rol"));

        mockMvc.perform(como(ADMIN, get(URL).param("usuario", ADMIN).param("tipo", "CAMBIO_ROL").param("resultado", "FALLIDO")))
            .andExpect(jsonPath("$.registros[0].codigoHttp").value(403))
            .andExpect(jsonPath("$.registros[0].motivo").isNotEmpty());
    }

    @Test
    void inicioYCierreDeSesionSeRegistranSinGuardarContrasenasNiTokens() throws Exception {
        String claveIncorrecta = "clave-equivocada-xyz-987";
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"" + USUARIO + "\",\"contrasena\":\"" + claveIncorrecta + "\"}"))
            .andExpect(status().isUnauthorized());
        String respuesta = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"" + USUARIO + "\",\"contrasena\":\"" + CONTRASENA + "\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(respuesta, "$.token");
        mockMvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().isOk());

        String auditoria = mockMvc.perform(como(ADMIN, get(URL).param("usuario", USUARIO).param("modulo", "AUTENTICACION")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.registros[*].tipoAccion", hasItem("INICIO_SESION")))
            .andExpect(jsonPath("$.registros[*].tipoAccion", hasItem("CIERRE_SESION")))
            .andExpect(jsonPath("$.registros[*].resultado", hasItem("FALLIDO")))
            .andExpect(jsonPath("$.registros[*].resultado", hasItem("EXITOSO")))
            .andReturn().getResponse().getContentAsString();

        assertFalse(auditoria.contains(claveIncorrecta), "La auditoría no debe contener contraseñas");
        assertFalse(auditoria.contains(CONTRASENA + "\""), "La auditoría no debe contener contraseñas");
        assertFalse(auditoria.contains(token), "La auditoría no debe contener tokens");
        assertFalse(auditoria.toLowerCase().contains("bearer"), "La auditoría no debe contener cabeceras de autorización");
    }

    // ---------------------------------------------------------------
    // FILTROS Y DETALLE
    // ---------------------------------------------------------------

    @Test
    void filtrosPorUsuarioTipoModuloResultadoOrigenYFechas() throws Exception {
        crearManualComo(ADMIN, "Revisión de filtros", LocalDate.now());
        String hoy = LocalDate.now().toString();
        String manana = LocalDate.now().plusDays(1).toString();

        mockMvc.perform(como(ADMIN, get(URL).param("usuario", "kevin_administrador")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total", greaterThan(0)))
            .andExpect(jsonPath("$.registros[*].usuarioCorreo", everyItem(is(ADMIN))));
        mockMvc.perform(como(ADMIN, get(URL).param("origen", "MANUAL")))
            .andExpect(jsonPath("$.registros[*].origen", everyItem(is("MANUAL"))))
            .andExpect(jsonPath("$.registros[*].tipoAccion", everyItem(is("REGISTRO_MANUAL"))));
        mockMvc.perform(como(ADMIN, get(URL).param("origen", "AUTOMATICO")))
            .andExpect(jsonPath("$.registros[*].origen", everyItem(is("AUTOMATICO"))));
        mockMvc.perform(como(ADMIN, get(URL).param("modulo", "AUDITORIA")))
            .andExpect(jsonPath("$.registros[*].modulo", everyItem(is("AUDITORIA"))));
        mockMvc.perform(como(ADMIN, get(URL).param("resultado", "EXITOSO")))
            .andExpect(jsonPath("$.registros[*].resultado", everyItem(is("EXITOSO"))));
        mockMvc.perform(como(ADMIN, get(URL).param("desde", hoy).param("hasta", hoy).param("origen", "MANUAL")))
            .andExpect(jsonPath("$.total", greaterThan(0)));
        mockMvc.perform(como(ADMIN, get(URL).param("desde", manana)))
            .andExpect(jsonPath("$.total").value(0))
            .andExpect(jsonPath("$.registros").isEmpty());

        // Fechas invertidas o valores no validos: 400.
        mockMvc.perform(como(ADMIN, get(URL).param("desde", manana).param("hasta", hoy)))
            .andExpect(status().isBadRequest());
        mockMvc.perform(como(ADMIN, get(URL).param("tipo", "INVENTADO")))
            .andExpect(status().isBadRequest());

        // Paginacion.
        mockMvc.perform(como(ADMIN, get(URL).param("tamano", "1")))
            .andExpect(jsonPath("$.registros.length()").value(1))
            .andExpect(jsonPath("$.tamano").value(1));
    }

    @Test
    void detalleDeUnRegistro() throws Exception {
        long id = crearManualComo(ADMIN, "Registro para detalle", LocalDate.now().minusDays(2));
        mockMvc.perform(como(ADMIN, get(URL + "/{id}", id)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.titulo").value("Registro para detalle"))
            .andExpect(jsonPath("$.fechaEvento").value(LocalDate.now().minusDays(2).toString()));
        mockMvc.perform(como(ADMIN, get(URL + "/{id}", 99_999_999L)))
            .andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------
    // REGISTROS MANUALES
    // ---------------------------------------------------------------

    @Test
    void losRegistrosManualesSeDistinguenDeLosAutomaticos() throws Exception {
        mockMvc.perform(como(ADMIN, post(URL + "/manuales").contentType(MediaType.APPLICATION_JSON)
                .content(manual("Mantenimiento del servidor", LocalDate.now()))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.origen").value("MANUAL"))
            .andExpect(jsonPath("$.origenEtiqueta").value("Registro manual"))
            .andExpect(jsonPath("$.tipoAccion").value("REGISTRO_MANUAL"))
            .andExpect(jsonPath("$.resultado").doesNotExist())
            .andExpect(jsonPath("$.codigoHttp").doesNotExist())
            .andExpect(jsonPath("$.categoria").value("MANTENIMIENTO"))
            .andExpect(jsonPath("$.usuarioCorreo").value(ADMIN))
            .andExpect(jsonPath("$.usuarioRol").value("ADMINISTRADOR"))
            .andExpect(jsonPath("$.observaciones").value("Sin novedades."));

        // Validaciones: titulo obligatorio, fecha no futura, categoria valida.
        mockMvc.perform(como(ADMIN, post(URL + "/manuales").contentType(MediaType.APPLICATION_JSON)
                .content(manual(" ", LocalDate.now()))))
            .andExpect(status().isBadRequest());
        mockMvc.perform(como(ADMIN, post(URL + "/manuales").contentType(MediaType.APPLICATION_JSON)
                .content(manual("Futuro", LocalDate.now().plusDays(3)))))
            .andExpect(status().isBadRequest());
        mockMvc.perform(como(ADMIN, post(URL + "/manuales").contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"X\",\"descripcion\":\"Y\",\"categoria\":\"NO_EXISTE\",\"fecha\":\"" + LocalDate.now() + "\"}")))
            .andExpect(status().isBadRequest());

        // Crear un registro manual no genera ademas un registro automatico.
        mockMvc.perform(como(ADMIN, get(URL).param("origen", "AUTOMATICO").param("modulo", "AUDITORIA").param("usuario", ADMIN)))
            .andExpect(jsonPath("$.registros[*].operacion", not(hasItem("POST /api/admin/auditoria/manuales"))));
    }

    // ---------------------------------------------------------------
    // INMUTABILIDAD
    // ---------------------------------------------------------------

    @Test
    void nadiePuedeEditarNiBorrarRegistros() throws Exception {
        long id = crearManualComo(ADMIN, "Registro inmutable", LocalDate.now());
        // Garantiza al menos un registro automatico visible para Kevin.
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"" + USUARIO + "\",\"contrasena\":\"incorrecta\"}"))
            .andExpect(status().isUnauthorized());
        long automatico = JsonPath.<Number>read(mockMvc.perform(como(ADMIN, get(URL).param("origen", "AUTOMATICO").param("tamano", "1")))
            .andReturn().getResponse().getContentAsString(), "$.registros[0].id").longValue();

        for (long objetivo : List.of(id, automatico)) {
            for (String correo : List.of(ADMIN, SUPER)) {
                mockMvc.perform(como(correo, delete(URL + "/{id}", objetivo))).andExpect(status().isMethodNotAllowed());
                mockMvc.perform(como(correo, put(URL + "/{id}", objetivo).contentType(MediaType.APPLICATION_JSON).content("{}")))
                    .andExpect(status().isMethodNotAllowed());
                mockMvc.perform(como(correo, patch(URL + "/{id}", objetivo).contentType(MediaType.APPLICATION_JSON).content("{}")))
                    .andExpect(status().isMethodNotAllowed());
            }
            mockMvc.perform(como(ADMIN, get(URL + "/{id}", objetivo))).andExpect(status().isOk());
        }

        // Tambien a nivel de persistencia: la entidad rechaza el borrado.
        RegistroAuditoria registro = registroRepository.findById(id).orElseThrow();
        assertThrows(Exception.class, () -> {
            registroRepository.delete(registro);
            registroRepository.flush();
        });
    }

    // ---------------------------------------------------------------
    // ALCANCE POR ROL Y RESUMEN
    // ---------------------------------------------------------------

    @Test
    void kevinNoVeLaActividadDelSuperUsuarioYAlexisVeTodo() throws Exception {
        mockMvc.perform(como(SUPER, get("/api/super/respaldos/catalogo"))).andExpect(status().isOk());
        long idAlexis = crearManualComo(SUPER, "Nota del superusuario", LocalDate.now());

        mockMvc.perform(como(SUPER, get(URL).param("usuario", SUPER).param("modulo", "RESPALDOS")))
            .andExpect(jsonPath("$.registros[0].tipoAccion").value("EXPORTACION"));
        mockMvc.perform(como(SUPER, get(URL + "/{id}", idAlexis))).andExpect(status().isOk());

        mockMvc.perform(como(ADMIN, get(URL).param("usuario", SUPER)))
            .andExpect(jsonPath("$.total").value(0));
        mockMvc.perform(como(ADMIN, get(URL).param("modulo", "RESPALDOS")))
            .andExpect(jsonPath("$.total").value(0));
        mockMvc.perform(como(ADMIN, get(URL + "/{id}", idAlexis))).andExpect(status().isNotFound());
        mockMvc.perform(como(ADMIN, get(URL + "/opciones")))
            .andExpect(jsonPath("$.modulos[*].valor", not(hasItem("RESPALDOS"))))
            .andExpect(jsonPath("$.modulos[*].valor", not(hasItem("CONFIGURACION"))))
            .andExpect(jsonPath("$.categoriasManuales[*].valor", hasItem("INCIDENCIA")));
        mockMvc.perform(como(SUPER, get(URL + "/opciones")))
            .andExpect(jsonPath("$.modulos[*].valor", hasItem("RESPALDOS")));
    }

    @Test
    void resumenCoherenteConLosRegistrosVisibles() throws Exception {
        crearManualComo(ADMIN, "Registro para resumen", LocalDate.now());
        for (String correo : List.of(ADMIN, SUPER)) {
            String resumen = mockMvc.perform(como(correo, get(URL + "/resumen")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
            long registros = ((Number) JsonPath.read(resumen, "$.registros")).longValue();
            long exitosos = ((Number) JsonPath.read(resumen, "$.exitosos")).longValue();
            long fallidos = ((Number) JsonPath.read(resumen, "$.fallidos")).longValue();
            long manuales = ((Number) JsonPath.read(resumen, "$.manuales")).longValue();
            long usuarios = ((Number) JsonPath.read(resumen, "$.usuariosConActividad")).longValue();
            // Cada registro automatico tiene resultado; los manuales no.
            assertEquals(registros, exitosos + fallidos + manuales);
            assertTrue(usuarios >= 1 && manuales >= 1);
            assertEquals(SUPER.equals(correo), JsonPath.<Boolean>read(resumen, "$.alcanceCompleto"));

            long totalLista = ((Number) JsonPath.read(mockMvc.perform(como(correo, get(URL)))
                .andReturn().getResponse().getContentAsString(), "$.total")).longValue();
            assertTrue(totalLista >= registros, "La lista y el resumen usan el mismo alcance");
        }
        mockMvc.perform(como(ADMIN, get("/api/panel/resumen")))
            .andExpect(jsonPath("$.registrosAuditoria", greaterThan(0)));
    }

    // ---------------------------------------------------------------

    private long crearManualComo(String correo, String titulo, LocalDate fecha) throws Exception {
        String json = mockMvc.perform(como(correo, post(URL + "/manuales")
                .contentType(MediaType.APPLICATION_JSON).content(manual(titulo, fecha))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private static String manual(String titulo, LocalDate fecha) {
        return "{\"titulo\":\"" + titulo + "\",\"descripcion\":\"Descripción de prueba\","
            + "\"categoria\":\"MANTENIMIENTO\",\"fecha\":\"" + fecha + "\",\"observaciones\":\"Sin novedades.\"}";
    }

    private long total(String correo, Map<String, String> filtros) throws Exception {
        MockHttpServletRequestBuilder peticion = get(URL);
        filtros.forEach(peticion::param);
        String json = mockMvc.perform(como(correo, peticion)).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.total")).longValue();
    }

    private MockHttpServletRequestBuilder como(String correo, MockHttpServletRequestBuilder peticion) {
        return peticion.header(HttpHeaders.AUTHORIZATION,
            "Bearer " + authService.login(new LoginRequest(correo, CONTRASENA)).token());
    }

    private Usuario cuenta(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo).orElseThrow();
    }
}
