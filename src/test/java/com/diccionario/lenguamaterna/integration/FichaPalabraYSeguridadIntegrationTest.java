package com.diccionario.lenguamaterna.integration;

import com.diccionario.lenguamaterna.dto.AuthDtos.LoginRequest;
import com.diccionario.lenguamaterna.entity.Lengua;
import com.diccionario.lenguamaterna.entity.Palabra;
import com.diccionario.lenguamaterna.entity.PuebloComunidad;
import com.diccionario.lenguamaterna.repository.LenguaRepository;
import com.diccionario.lenguamaterna.repository.PalabraRepository;
import com.diccionario.lenguamaterna.repository.PuebloComunidadRepository;
import com.diccionario.lenguamaterna.service.AuthService;
import com.diccionario.lenguamaterna.service.CatalogoTexto;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.storage.image-dir=target/test-image-uploads")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FichaPalabraYSeguridadIntegrationTest {

    private static final String SUPER_USUARIO_CORREO = "alexis_superusuario@diccionario.local";
    private static final String ADMINISTRADOR_CORREO = "kevin_administrador@diccionario.local";
    private static final String EDITOR_CORREO = "vanessa_editor@diccionario.local";
    private static final String USUARIO_CORREO = "karen_usuario@diccionario.local";
    private static final String CONTRASENA = "123456";

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private PalabraRepository palabraRepository;
    @Autowired private LenguaRepository lenguaRepository;
    @Autowired private PuebloComunidadRepository puebloRepository;

    // ---------------------------------------------------------------
    // FICHA COMPLETA
    // ---------------------------------------------------------------

    @Test
    void fichaIncluyeContextoTerritorialDeLaLengua() throws Exception {
        Palabra palabra = palabraDePrueba();

        mockMvc.perform(consultar("/api/diccionario/palabras/{id}/ficha", palabra.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.palabra.id").value(palabra.getId()))
            .andExpect(jsonPath("$.palabra.lengua.nombre").value("Inga"))
            .andExpect(jsonPath("$.pueblo.nombre").value("Inga"))
            .andExpect(jsonPath("$.pueblo.tipo").value("PUEBLO_INDIGENA"))
            .andExpect(jsonPath("$.departamentos", hasItem("Putumayo")))
            .andExpect(jsonPath("$.departamentos", hasItem("Nariño")))
            .andExpect(jsonPath("$.regiones", hasItem(containsString("Pacífica"))))
            // Sin documentacion propia: no se inventa informacion ni fuente.
            .andExpect(jsonPath("$.informacionCultural").value(nullValue()))
            .andExpect(jsonPath("$.fuenteNombre").value(nullValue()));

        mockMvc.perform(consultar("/api/diccionario/palabras/999999/ficha"))
            .andExpect(status().isNotFound());
    }

    @Test
    void documentacionDeLaPalabraRequiereRolEditorialYFuente() throws Exception {
        Palabra palabra = palabraDePrueba();
        String ruta = "/api/admin/palabras/" + palabra.getId() + "/documentacion";

        mockMvc.perform(patch(ruta).contentType(MediaType.APPLICATION_JSON)
                .content("{\"informacionCultural\": \"Texto\"}"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(patch(ruta)
                .header(HttpHeaders.AUTHORIZATION, bearer(USUARIO_CORREO))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"informacionCultural\": \"Texto\", \"fuenteNombre\": \"Fuente\"}"))
            .andExpect(status().isForbidden());

        // Informacion cultural sin fuente: rechazada.
        mockMvc.perform(patch(ruta)
                .header(HttpHeaders.AUTHORIZATION, bearer(EDITOR_CORREO))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"informacionCultural\": \"Texto sin fuente\"}"))
            .andExpect(status().isBadRequest());

        // URL no HTTP: rechazada.
        mockMvc.perform(patch(ruta)
                .header(HttpHeaders.AUTHORIZATION, bearer(EDITOR_CORREO))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fuenteNombre\": \"Fuente\", \"fuenteUrl\": \"javascript:alert(1)\"}"))
            .andExpect(status().isBadRequest());

        mockMvc.perform(patch(ruta)
                .header(HttpHeaders.AUTHORIZATION, bearer(EDITOR_CORREO))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"informacionCultural": "Texto de prueba", "fuenteNombre": "Fuente de prueba",
                     "fuenteUrl": "https://ejemplo.org/fuente"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.informacionCultural").value("Texto de prueba"))
            .andExpect(jsonPath("$.fuenteUrl").value("https://ejemplo.org/fuente"));
    }

    // ---------------------------------------------------------------
    // ADMINISTRACION DE USUARIOS: SOLO SUPER_USUARIO
    // ---------------------------------------------------------------

    @Test
    void soloSuperUsuarioAdministraUsuarios() throws Exception {
        String nuevoUsuario = """
            {"nombre": "Cuenta prueba roles", "correo": "roles.%s@test.com",
             "contrasena": "Clave123456", "rol": "USUARIO"}
            """;

        for (String correo : new String[] {USUARIO_CORREO, EDITOR_CORREO, ADMINISTRADOR_CORREO}) {
            mockMvc.perform(get("/api/usuarios").header(HttpHeaders.AUTHORIZATION, bearer(correo)))
                .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/usuarios")
                    .header(HttpHeaders.AUTHORIZATION, bearer(correo))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(nuevoUsuario.formatted("denegado")))
                .andExpect(status().isForbidden());
        }

        mockMvc.perform(get("/api/usuarios").header(HttpHeaders.AUTHORIZATION, bearer(SUPER_USUARIO_CORREO)))
            .andExpect(status().isOk());
        mockMvc.perform(get("/api/usuarios"))
            .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------
    // MANEJO DE ERRORES Y VALIDACION DE ARCHIVOS
    // ---------------------------------------------------------------

    @Test
    void parametrosMalFormadosDevuelven400SinExponerDetallesInternos() throws Exception {
        mockMvc.perform(get("/api/diccionario/palabras/abc"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(consultar("/api/diccionario/palabras/abc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error", containsString("formato no válido")))
            .andExpect(jsonPath("$.error", not(containsString("Exception"))));

        mockMvc.perform(consultar("/api/diccionario/relaciones-territoriales").param("lenguaId", "x"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void imagenConTipoMimeFalsificadoEsRechazada() throws Exception {
        PuebloComunidad inga = puebloRepository.findAll().stream()
            .filter(p -> CatalogoTexto.mismoNombre(p.getNombre(), "Inga")).findFirst().orElseThrow();
        MockMultipartFile falsa = new MockMultipartFile(
            "imagen", "foto.jpg", "image/jpeg", "<html>no soy una imagen</html>".getBytes());

        mockMvc.perform(multipart("/api/admin/catalogo/imagenes/PUEBLO/{id}", inga.getId())
                .file(falsa)
                .header(HttpHeaders.AUTHORIZATION, bearer(EDITOR_CORREO)))
            .andExpect(status().isBadRequest());

        mockMvc.perform(multipart("/api/admin/catalogo/imagenes/PUEBLO/{id}", inga.getId())
                .file(falsa)
                .header(HttpHeaders.AUTHORIZATION, bearer(USUARIO_CORREO)))
            .andExpect(status().isForbidden());
    }

    @Test
    void cargaDeAudioEstaProtegidaPorRol() throws Exception {
        MockMultipartFile audio = new MockMultipartFile(
            "file", "audio.mp3", "audio/mpeg", "ID3 contenido".getBytes());

        mockMvc.perform(multipart("/api/admin/audio/upload").file(audio))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(multipart("/api/admin/audio/upload").file(audio)
                .header(HttpHeaders.AUTHORIZATION, bearer(USUARIO_CORREO)))
            .andExpect(status().isForbidden());

        MockMultipartFile falso = new MockMultipartFile(
            "file", "audio.mp3", "audio/mpeg", "texto plano".getBytes());
        mockMvc.perform(multipart("/api/admin/audio/upload").file(falso)
                .header(HttpHeaders.AUTHORIZATION, bearer(EDITOR_CORREO)))
            .andExpect(status().isBadRequest());

        // Una solicitud que no es multipart es un error del cliente (400), no un 500.
        mockMvc.perform(post("/api/admin/audio/upload")
                .header(HttpHeaders.AUTHORIZATION, bearer(EDITOR_CORREO)))
            .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------
    // FRONTEND: RECURSOS E INTEGRACION DE ENDPOINTS
    // ---------------------------------------------------------------

    @Test
    void frontendIncluyeNavegacionTerritorialConEndpointsReales() throws Exception {
        // La aplicacion del diccionario vive en diccionario.html (modulo privado).
        mockMvc.perform(get("/diccionario.html"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("id=\"territoryView\"")))
            .andExpect(content().string(containsString("data-section-link=\"territory\"")))
            .andExpect(content().string(containsString("data-usuario-only data-section-link=\"favorites\"")));

        mockMvc.perform(get("/js/app.js"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("/api/diccionario/regiones-naturales")))
            .andExpect(content().string(containsString("/api/diccionario/departamentos/catalogo?regionId=")))
            .andExpect(content().string(containsString("/api/diccionario/relaciones-territoriales?departamentoId=")))
            .andExpect(content().string(containsString("/api/diccionario/pueblos-comunidades/catalogo/")))
            .andExpect(content().string(containsString("/ficha")))
            .andExpect(content().string(containsString("function territoryError(")))
            .andExpect(content().string(containsString("function cachedRequest(")));

        // El token interno del microservicio nunca debe llegar al navegador.
        mockMvc.perform(get("/js/api.js"))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("X-Internal-Token"))));
        // La ficha PDF (solo USUARIO) se descarga desde app.js por la ruta oficial;
        // ningun script usa la ruta obsoleta /api/admin/reportes.
        mockMvc.perform(get("/js/app.js"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("/api/usuario/palabras/")))
            .andExpect(content().string(not(containsString("/api/admin/reportes"))));
        mockMvc.perform(get("/admin.html"))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("reportes.js"))));
    }

    @Test
    void portadaPublicaPresentaElProgramaYConduceAlInicioDeSesion() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk());
        // Los recursos estaticos se leen como UTF-8 (la pagina declara <meta charset="UTF-8">).
        String portada = mockMvc.perform(get("/index.html"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        for (String esperado : List.of(
                "Diccionario de Lenguas Maternas de Colombia",
                "Un espacio digital para conocer, preservar y valorar la riqueza lingüística y cultural "
                    + "de los pueblos y comunidades de Colombia, mediante palabras, significados y "
                    + "saberes de sus lenguas maternas",
                ">Explorar Diccionario</a>",
                ">Conocer los Pueblos</a>",
                ">Iniciar sesión</a>",
                "href=\"/login.html?next=/panel.html%23palabras\"",
                "Palabras y significados", "Lenguas", "Pueblos y territorios", "Saberes culturales")) {
            assertTrue(portada.contains(esperado), "La portada debe contener: " + esperado);
        }
        // La portada no consume ningun endpoint privado del diccionario.
        assertFalse(portada.contains("/api/diccionario"));
        mockMvc.perform(get("/js/portada.js"))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("/api/diccionario"))));
    }

    @Test
    void panelDefineMenusPorRolYUsaEndpointsProtegidos() throws Exception {
        mockMvc.perform(get("/panel.html")).andExpect(status().isOk());
        mockMvc.perform(get("/js/panel.js"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("USUARIO: [")))
            .andExpect(content().string(containsString("EDITOR: [")))
            .andExpect(content().string(containsString("ADMINISTRADOR: [")))
            .andExpect(content().string(containsString("SUPER_USUARIO: [")))
            .andExpect(content().string(containsString("/api/panel/resumen")))
            .andExpect(content().string(containsString("/api/editorial/palabras")))
            .andExpect(content().string(not(containsString("X-Internal-Token"))));
    }

    // ---------------------------------------------------------------

    /** Palabra de prueba (se revierte al terminar cada prueba). */
    private Palabra palabraDePrueba() {
        Lengua inga = lenguaRepository.findByNombreIgnoreCase("Inga").orElseThrow();
        Palabra palabra = new Palabra();
        palabra.setEspanol("Palabra de prueba");
        palabra.setCategoria("Prueba");
        palabra.setSignificado("Registro temporal de prueba automatizada.");
        palabra.setLengua(inga);
        palabra.setPuebloComunidad("Inga");
        return palabraRepository.saveAndFlush(palabra);
    }

    /** Las consultas del diccionario requieren sesion: se usa la cuenta USUARIO (Karen). */
    private MockHttpServletRequestBuilder consultar(String url, Object... variables) {
        return get(url, variables).header(HttpHeaders.AUTHORIZATION, bearer(USUARIO_CORREO));
    }

    private String bearer(String correo) {
        return "Bearer " + authService.login(new LoginRequest(correo, CONTRASENA)).token();
    }
}
