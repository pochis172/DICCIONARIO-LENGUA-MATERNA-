package com.diccionario.lenguamaterna.integration;

import java.nio.charset.StandardCharsets;
import com.diccionario.lenguamaterna.dto.AuthDtos.LoginRequest;
import com.diccionario.lenguamaterna.entity.Lengua;
import com.diccionario.lenguamaterna.entity.Usuario;
import com.diccionario.lenguamaterna.repository.LenguaRepository;
import com.diccionario.lenguamaterna.repository.RegionRepository;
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

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.isOneOf;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Flujo editorial (borrador -> revision -> aprobacion/rechazo -> publicacion)
 * y matriz de permisos por rol, comprobados contra los endpoints reales.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EditorialYPermisosIntegrationTest {

    private static final String SUPER = "alexis_superusuario@diccionario.local";
    private static final String ADMIN = "kevin_administrador@diccionario.local";
    private static final String EDITOR = "vanessa_editor@diccionario.local";
    private static final String USUARIO = "karen_usuario@diccionario.local";
    private static final String CONTRASENA = "123456";

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private LenguaRepository lenguaRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RegionRepository regionRepository;

    // ---------------------------------------------------------------
    // FLUJO EDITORIAL
    // ---------------------------------------------------------------

    @Test
    void flujoEditorialCompletoConRechazoYAprobacion() throws Exception {
        long id = crearPalabra(EDITOR, "Borrador editorial de prueba");

        // El borrador no es visible para Karen, pero si para el rol editorial.
        mockMvc.perform(como(USUARIO, get("/api/diccionario/palabras/{id}", id)))
            .andExpect(status().isNotFound());
        mockMvc.perform(como(USUARIO, get("/api/diccionario/palabras/{id}/ficha", id)))
            .andExpect(status().isNotFound());
        mockMvc.perform(como(USUARIO, get("/api/diccionario/palabras").param("q", "Borrador editorial")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].id", not(hasItem((int) id))));
        mockMvc.perform(como(EDITOR, get("/api/diccionario/palabras/{id}", id)))
            .andExpect(status().isOk());
        mockMvc.perform(como(EDITOR, get("/api/editorial/palabras").param("estado", "BORRADOR")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].palabraId", hasItem((int) id)));

        // Karen no accede al modulo editorial; el editor no aprueba; el administrador no envia.
        mockMvc.perform(como(USUARIO, get("/api/editorial/palabras")))
            .andExpect(status().isForbidden());
        mockMvc.perform(revision(EDITOR, id, "APROBAR", null))
            .andExpect(status().isForbidden());
        mockMvc.perform(como(ADMIN, post("/api/editorial/palabras/{id}/enviar-revision", id)))
            .andExpect(status().isForbidden());

        // Revisar algo que no esta en revision: 409.
        mockMvc.perform(revision(ADMIN, id, "APROBAR", null))
            .andExpect(status().isConflict());

        mockMvc.perform(como(EDITOR, post("/api/editorial/palabras/{id}/enviar-revision", id)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("EN_REVISION"));
        mockMvc.perform(como(EDITOR, post("/api/editorial/palabras/{id}/enviar-revision", id)))
            .andExpect(status().isConflict());

        // Rechazo sin observaciones: 400. Con observaciones: RECHAZADA.
        mockMvc.perform(revision(ADMIN, id, "RECHAZAR", "  "))
            .andExpect(status().isBadRequest());
        mockMvc.perform(revision(ADMIN, id, "RECHAZAR", "Falta la fuente del significado."))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("RECHAZADA"))
            .andExpect(jsonPath("$.observacionesRevision").value("Falta la fuente del significado."))
            .andExpect(jsonPath("$.revisadoPor").value(ADMIN));
        mockMvc.perform(como(USUARIO, get("/api/diccionario/palabras/{id}", id)))
            .andExpect(status().isNotFound());

        // Corregido y reenviado; el administrador aprueba y Karen ya puede verlo.
        mockMvc.perform(como(EDITOR, post("/api/editorial/palabras/{id}/enviar-revision", id)))
            .andExpect(status().isOk());
        mockMvc.perform(revision(ADMIN, id, "APROBAR", null))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("PUBLICADA"))
            .andExpect(jsonPath("$.creadoPor").value(EDITOR));
        mockMvc.perform(como(USUARIO, get("/api/diccionario/palabras/{id}", id)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.espanol").value("Borrador editorial de prueba"));

        // El historial de cambios se conserva completo y en orden.
        String historial = mockMvc.perform(como(ADMIN, get("/api/editorial/palabras/{id}/historial", id)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        List<String> acciones = JsonPath.read(historial, "$[*].accion");
        assertEquals(List.of("CREACION", "ENVIO_A_REVISION", "RECHAZO", "ENVIO_A_REVISION", "APROBACION"), acciones);

        mockMvc.perform(como(USUARIO, get("/api/editorial/palabras/{id}/historial", id)))
            .andExpect(status().isForbidden());
    }

    @Test
    void nadieApruebaContenidoEnElQueParticipo() throws Exception {
        long id = crearPalabra(EDITOR, "Palabra con varios autores");

        // El superusuario documenta la palabra: queda como participante.
        mockMvc.perform(como(SUPER, patch("/api/admin/palabras/{id}/documentacion", id))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fuenteNombre\": \"Fuente de prueba\"}"))
            .andExpect(status().isOk());

        // El editor vuelve a modificarla (vuelve a BORRADOR) y la envia.
        mockMvc.perform(como(EDITOR, patch("/api/admin/palabras/{id}", id))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"significado\": \"Significado corregido de prueba\"}"))
            .andExpect(status().isOk());
        mockMvc.perform(como(EDITOR, post("/api/editorial/palabras/{id}/enviar-revision", id)))
            .andExpect(status().isOk());

        // Aunque ya no es el ultimo en modificar, el historial lo identifica: 403.
        mockMvc.perform(revision(SUPER, id, "APROBAR", null))
            .andExpect(status().isForbidden());

        // Un administrador ajeno al contenido si puede aprobar.
        mockMvc.perform(revision(ADMIN, id, "APROBAR", null))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("PUBLICADA"));
    }

    @Test
    void contenidoCreadoPorRolAprobadorSePublicaDirectamente() throws Exception {
        long id = crearPalabra(ADMIN, "Palabra publicada por administrador");

        mockMvc.perform(como(USUARIO, get("/api/diccionario/palabras/{id}", id)))
            .andExpect(status().isOk());
        mockMvc.perform(como(ADMIN, get("/api/editorial/palabras/{id}/historial", id)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].accion").value("CREACION_Y_PUBLICACION"))
            .andExpect(jsonPath("$[0].usuarioRol").value("ADMINISTRADOR"));
    }

    // ---------------------------------------------------------------
    // PROPUESTAS TERRITORIALES (EDITOR propone, ADMINISTRADOR decide)
    // ---------------------------------------------------------------

    @Test
    void editorSoloProponeCambiosTerritoriales() throws Exception {
        String propuesta = """
            {"tipo": "RELACION", "descripcion": "Propuesta de prueba automatizada",
             "fuenteNombre": "Fuente de prueba", "fuenteUrl": "https://ejemplo.org/prueba"}
            """;

        mockMvc.perform(como(USUARIO, post("/api/editorial/propuestas-territoriales"))
                .contentType(MediaType.APPLICATION_JSON).content(propuesta))
            .andExpect(status().isForbidden());
        mockMvc.perform(como(EDITOR, post("/api/editorial/propuestas-territoriales"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"tipo\": \"OTRO\", \"descripcion\": \"x\"}"))
            .andExpect(status().isBadRequest());

        String creada = mockMvc.perform(como(EDITOR, post("/api/editorial/propuestas-territoriales"))
                .contentType(MediaType.APPLICATION_JSON).content(propuesta))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.estado").value("PENDIENTE"))
            .andExpect(jsonPath("$.propuestoPor").value(EDITOR))
            .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(creada, "$.id")).longValue();

        mockMvc.perform(como(EDITOR, get("/api/editorial/propuestas-territoriales")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].propuestoPor", everyItem(org.hamcrest.Matchers.equalToIgnoringCase(EDITOR))));

        String decision = "{\"decision\": \"%s\", \"observaciones\": %s}";
        mockMvc.perform(como(EDITOR, patch("/api/editorial/propuestas-territoriales/{id}/revision", id))
                .contentType(MediaType.APPLICATION_JSON).content(decision.formatted("APROBAR", "null")))
            .andExpect(status().isForbidden());
        mockMvc.perform(como(ADMIN, patch("/api/editorial/propuestas-territoriales/{id}/revision", id))
                .contentType(MediaType.APPLICATION_JSON).content(decision.formatted("RECHAZAR", "null")))
            .andExpect(status().isBadRequest());
        mockMvc.perform(como(ADMIN, patch("/api/editorial/propuestas-territoriales/{id}/revision", id))
                .contentType(MediaType.APPLICATION_JSON).content(decision.formatted("APROBAR", "\"Verificada\"")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("APROBADA"))
            .andExpect(jsonPath("$.revisadoPor").value(ADMIN));
        mockMvc.perform(como(SUPER, patch("/api/editorial/propuestas-territoriales/{id}/revision", id))
                .contentType(MediaType.APPLICATION_JSON).content(decision.formatted("APROBAR", "null")))
            .andExpect(status().isConflict());
    }

    // ---------------------------------------------------------------
    // CUENTAS: ADMINISTRADOR LIMITADO, SIN ESCALADA DE PRIVILEGIOS
    // ---------------------------------------------------------------

    @Test
    void administradorGestionaSoloCuentasUsuarioYEditor() throws Exception {
        Usuario karen = cuenta(USUARIO);
        Usuario kevin = cuenta(ADMIN);
        Usuario alexis = cuenta(SUPER);

        mockMvc.perform(como(ADMIN, get("/api/admin/cuentas")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].rol", everyItem(isOneOf("USUARIO", "EDITOR"))));
        mockMvc.perform(como(EDITOR, get("/api/admin/cuentas")))
            .andExpect(status().isForbidden());
        mockMvc.perform(como(USUARIO, get("/api/admin/cuentas")))
            .andExpect(status().isForbidden());

        // No puede elevar a nadie a ADMINISTRADOR ni SUPER_USUARIO.
        mockMvc.perform(cambiarRol(ADMIN, karen.getId(), "ADMINISTRADOR"))
            .andExpect(status().isForbidden());
        mockMvc.perform(cambiarRol(ADMIN, karen.getId(), "SUPER_USUARIO"))
            .andExpect(status().isForbidden());
        // No puede tocar superusuarios ni su propia cuenta.
        mockMvc.perform(cambiarRol(ADMIN, alexis.getId(), "USUARIO"))
            .andExpect(status().isForbidden());
        mockMvc.perform(como(ADMIN, patch("/api/admin/cuentas/{id}/estado", alexis.getId()))
                .contentType(MediaType.APPLICATION_JSON).content("{\"activo\": false}"))
            .andExpect(status().isForbidden());
        mockMvc.perform(cambiarRol(ADMIN, kevin.getId(), "SUPER_USUARIO"))
            .andExpect(status().isForbidden());

        // Si puede cambiar entre USUARIO y EDITOR (se revierte al terminar la prueba).
        mockMvc.perform(cambiarRol(ADMIN, karen.getId(), "EDITOR"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rol").value("EDITOR"));

        // La accion queda en la auditoria.
        mockMvc.perform(como(ADMIN, get("/api/admin/auditoria").param("tipo", "CAMBIO_ROL").param("usuario", ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.registros[*].tipoAccion", hasItem("CAMBIO_ROL")))
            .andExpect(jsonPath("$.registros[*].resultado", hasItem("EXITOSO")));
    }

    @Test
    void auditoriaYFuncionesCriticasSegunRol() throws Exception {
        for (String correo : List.of(ADMIN, SUPER)) {
            mockMvc.perform(como(correo, get("/api/admin/auditoria"))).andExpect(status().isOk());
            mockMvc.perform(como(correo, get("/api/admin/actividad-reciente"))).andExpect(status().isOk());
        }
        for (String correo : List.of(EDITOR, USUARIO)) {
            mockMvc.perform(como(correo, get("/api/admin/auditoria"))).andExpect(status().isForbidden());
        }

        // Configuracion critica y respaldos: exclusivos del SUPER_USUARIO.
        for (String correo : List.of(ADMIN, EDITOR, USUARIO)) {
            mockMvc.perform(como(correo, get("/api/super/sistema"))).andExpect(status().isForbidden());
            mockMvc.perform(como(correo, get("/api/super/respaldos/catalogo"))).andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/api/super/sistema")).andExpect(status().isUnauthorized());

        mockMvc.perform(como(SUPER, get("/api/super/sistema")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tokenInternoConfigurado").isBoolean())
            .andExpect(content().string(not(containsString("jwtSecret"))))
            .andExpect(content().string(not(containsString("password"))));
        mockMvc.perform(como(SUPER, get("/api/super/respaldos/catalogo")))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment")))
            .andExpect(jsonPath("$.departamentos").isArray());
    }

    // ---------------------------------------------------------------
    // FUNCIONES PERSONALES DE KAREN (SIN HERENCIA ENTRE ROLES)
    // ---------------------------------------------------------------

    @Test
    void favoritosEHistorialSonExclusivosDelRolUsuario() throws Exception {
        mockMvc.perform(como(USUARIO, get("/api/usuario/favoritos"))).andExpect(status().isOk());
        mockMvc.perform(como(USUARIO, get("/api/usuario/historial"))).andExpect(status().isOk());

        for (String correo : List.of(EDITOR, ADMIN, SUPER)) {
            mockMvc.perform(como(correo, get("/api/usuario/favoritos"))).andExpect(status().isForbidden());
            mockMvc.perform(como(correo, get("/api/usuario/historial"))).andExpect(status().isForbidden());
            mockMvc.perform(como(correo, post("/api/usuario/favoritos/1"))).andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/api/usuario/favoritos")).andExpect(status().isUnauthorized());
    }

    @Test
    void favoritosEHistorialNoExponenContenidoNoPublicado() throws Exception {
        // Un borrador no se puede guardar como favorito manipulando el identificador.
        long borrador = crearPalabra(EDITOR, "Borrador no favorito");
        mockMvc.perform(como(USUARIO, post("/api/usuario/favoritos/{id}", borrador)))
            .andExpect(status().isNotFound());

        // Un favorito publicado deja de mostrarse si vuelve a revision tras una edicion.
        long publicada = crearPalabra(ADMIN, "Palabra favorita de prueba");
        mockMvc.perform(como(USUARIO, post("/api/usuario/favoritos/{id}", publicada)))
            .andExpect(status().is2xxSuccessful());
        mockMvc.perform(como(USUARIO, get("/api/usuario/favoritos")))
            .andExpect(jsonPath("$[*].palabra.id", hasItem((int) publicada)));
        int favoritosAntes = JsonPath.read(mockMvc.perform(como(USUARIO, get("/api/panel/resumen")))
            .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8), "$.misFavoritos");

        mockMvc.perform(como(EDITOR, patch("/api/admin/palabras/{id}", publicada))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"significado\": \"Cambio pendiente de revision\"}"))
            .andExpect(status().isOk());
        mockMvc.perform(como(USUARIO, get("/api/usuario/favoritos")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].palabra.id", not(hasItem((int) publicada))))
            .andExpect(content().string(not(containsString("Cambio pendiente de revision"))));
        // El contador del panel coincide con el listado: no cuenta la palabra en revision.
        mockMvc.perform(como(USUARIO, get("/api/panel/resumen")))
            .andExpect(jsonPath("$.misFavoritos").value(favoritosAntes - 1));
    }

    @Test
    void cerrarSesionRevocaElTokenEnElServidor() throws Exception {
        String token = "Bearer " + authService.login(new LoginRequest(USUARIO, CONTRASENA)).token();

        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, token))
            .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, token))
            .andExpect(status().isOk());

        // El mismo token ya no sirve, aunque no haya expirado.
        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, token))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/diccionario/palabras").header(HttpHeaders.AUTHORIZATION, token))
            .andExpect(status().isUnauthorized());

        // Un inicio de sesion nuevo funciona con normalidad.
        mockMvc.perform(como(USUARIO, get("/api/auth/me"))).andExpect(status().isOk());
    }

    @Test
    void resumenDelPanelDependeDelRol() throws Exception {
        mockMvc.perform(get("/api/panel/resumen")).andExpect(status().isUnauthorized());

        mockMvc.perform(como(USUARIO, get("/api/panel/resumen")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rol").value("USUARIO"))
            .andExpect(jsonPath("$.misFavoritos").exists())
            .andExpect(jsonPath("$.usuarios").exists())
            .andExpect(jsonPath("$.cuentasInactivas").doesNotExist())
            .andExpect(jsonPath("$.misBorradores").doesNotExist());

        mockMvc.perform(como(EDITOR, get("/api/panel/resumen")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.misBorradores").exists())
            .andExpect(jsonPath("$.misFavoritos").doesNotExist())
            .andExpect(jsonPath("$.usuarios").exists())
            .andExpect(jsonPath("$.cuentasInactivas").doesNotExist());

        mockMvc.perform(como(ADMIN, get("/api/panel/resumen")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.pendientesRevision").exists())
            .andExpect(jsonPath("$.superusuarios").doesNotExist())
            .andExpect(jsonPath("$.misFavoritos").doesNotExist());

        mockMvc.perform(como(SUPER, get("/api/panel/resumen")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.superusuarios").exists())
            .andExpect(jsonPath("$.pendientesRevision").exists());
    }

    @Test
    void catalogosNoSonEditablesPorEditorNiUsuario() throws Exception {
        // Cuerpos validos: asi el 403 proviene de la regla de permisos y no de la validacion.
        long regionId = regionRepository.findByCodigo("ANDINA").orElseThrow().getId();
        String lengua = "{\"nombre\": \"Lengua de prueba\", \"regionId\": " + regionId + "}";
        String departamento = "{\"nombre\": \"Departamento de prueba\", \"regionIds\": [" + regionId + "]}";
        for (String correo : List.of(EDITOR, USUARIO)) {
            mockMvc.perform(como(correo, post("/api/admin/lenguas"))
                    .contentType(MediaType.APPLICATION_JSON).content(lengua))
                .andExpect(status().isForbidden());
            mockMvc.perform(como(correo, post("/api/admin/departamentos"))
                    .contentType(MediaType.APPLICATION_JSON).content(departamento))
                .andExpect(status().isForbidden());
        }
    }

    // ---------------------------------------------------------------

    private long crearPalabra(String correo, String espanol) throws Exception {
        Lengua inga = lenguaRepository.findByNombreIgnoreCase("Inga").orElseThrow();
        String cuerpo = """
            {"espanol": "%s", "categoria": "Prueba", "significado": "Registro temporal de prueba automatizada.",
             "lenguaId": %d, "traducciones": [], "ejemplos": [], "audios": []}
            """.formatted(espanol, inga.getId());
        String respuesta = mockMvc.perform(como(correo, post("/api/admin/palabras"))
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
            .andExpect(status().is2xxSuccessful())
            .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(respuesta, "$.id")).longValue();
    }

    private MockHttpServletRequestBuilder revision(String correo, long id, String decision, String observaciones) {
        String obs = observaciones == null ? "null" : "\"" + observaciones + "\"";
        return como(correo, post("/api/editorial/palabras/{id}/revision", id))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"decision\": \"" + decision + "\", \"observaciones\": " + obs + "}");
    }

    private MockHttpServletRequestBuilder cambiarRol(String correo, long id, String rol) {
        return como(correo, patch("/api/admin/cuentas/{id}/rol", id))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"rol\": \"" + rol + "\"}");
    }

    private MockHttpServletRequestBuilder como(String correo, MockHttpServletRequestBuilder peticion) {
        return peticion.header(HttpHeaders.AUTHORIZATION,
            "Bearer " + authService.login(new LoginRequest(correo, CONTRASENA)).token());
    }

    private Usuario cuenta(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo).orElseThrow();
    }
}
