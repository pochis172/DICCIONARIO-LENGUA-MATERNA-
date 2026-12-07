package com.diccionario.lenguamaterna.integration;

import com.diccionario.lenguamaterna.entity.Palabra;
import com.diccionario.lenguamaterna.repository.AuditoriaSugerenciaRepository;
import com.diccionario.lenguamaterna.repository.LenguaRepository;
import com.diccionario.lenguamaterna.repository.PalabraRepository;
import com.diccionario.lenguamaterna.repository.SugerenciaRepository;
import com.diccionario.lenguamaterna.service.AuthService;
import com.diccionario.lenguamaterna.dto.AuthDtos.LoginRequest;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SugerenciasModeracionControllerIntegrationTest {

    private static final String SUPER_USUARIO = "alexis_superusuario@diccionario.local";
    private static final String ADMINISTRADOR = "kevin_administrador@diccionario.local";
    private static final String EDITOR = "vanessa_editor@diccionario.local";
    private static final String USUARIO = "karen_usuario@diccionario.local";
    private static final String PASSWORD = "123456";

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private LenguaRepository lenguaRepository;
    @Autowired private PalabraRepository palabraRepository;
    @Autowired private SugerenciaRepository sugerenciaRepository;
    @Autowired private AuditoriaSugerenciaRepository auditoriaRepository;

    @Test
    void soloAdministradorYSuperUsuarioPuedenConsultarModeracion() throws Exception {
        mockMvc.perform(get("/api/admin/sugerencias"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/sugerencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "palabraSugerida":"Sin autenticación",
                                  "posibleTraduccion":"traducción",
                                  "lenguaId":1,
                                  "significado":"Significado"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        for (String correo : new String[]{USUARIO, EDITOR}) {
            String token = tokenPara(correo);
            crearSugerencia(token, "Propuesta " + correo);
            mockMvc.perform(get("/api/sugerencias/mias")
                            .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].estado").value("PENDIENTE"));
            mockMvc.perform(get("/api/admin/sugerencias")
                            .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(patch("/api/admin/sugerencias/999/estado")
                            .header(HttpHeaders.AUTHORIZATION, bearer(token))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"estado":"RECHAZADA","motivoRechazo":"No autorizado"}
                                    """))
                    .andExpect(status().isForbidden());
        }

        for (String correo : new String[]{ADMINISTRADOR, SUPER_USUARIO}) {
            String token = tokenPara(correo);
            crearSugerencia(token, "Propuesta " + correo);
            mockMvc.perform(get("/api/sugerencias/mias")
                            .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].estado").value("PENDIENTE"));
            mockMvc.perform(get("/api/admin/sugerencias")
                            .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void aprobarCreaPalabraYAuditoriaEnUnaOperacionYEsIdempotente() throws Exception {
        String palabra = "Auditada " + System.nanoTime();
        long suggestionId = crearSugerencia(tokenPara(USUARIO), palabra);
        long languageId = lenguaRepository.findAll().get(0).getId();
        long palabrasAntes = palabraRepository.count();
        String request = aprobacion(palabra, languageId);
        String adminToken = tokenPara(ADMINISTRADOR);

        mockMvc.perform(patch("/api/admin/sugerencias/{id}/estado", suggestionId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADA"))
                .andExpect(jsonPath("$.revisadoPor").value("Kevin"))
                .andExpect(jsonPath("$.fechaRevision").isNotEmpty());

        assertEquals(palabrasAntes + 1, palabraRepository.count());

        long superSuggestion = crearSugerencia(tokenPara(USUARIO), "Super aprueba " + System.nanoTime());
        String superWord = sugerenciaRepository.findById(superSuggestion).orElseThrow().getPalabraSugerida();
        mockMvc.perform(patch("/api/admin/sugerencias/{id}/estado", superSuggestion)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenPara(SUPER_USUARIO)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aprobacion(superWord, languageId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADA"));
        assertEquals(palabrasAntes + 2, palabraRepository.count());
        assertTrue(palabraRepository.existsByEspanolIgnoreCaseAndLengua_Id(palabra, languageId));
        assertEquals("APROBADA", sugerenciaRepository.findById(suggestionId).orElseThrow().getEstado());
        assertEquals(1, auditoriaRepository.findAll().stream()
                .filter(a -> a.getSugerencia().getId().equals(suggestionId))
                .count());

        mockMvc.perform(patch("/api/admin/sugerencias/{id}/estado", suggestionId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict());
        assertEquals(palabrasAntes + 2, palabraRepository.count());
    }

    @Test
    void noPermiteAutoAprobacionDuplicadosNiRechazoSinMotivo() throws Exception {
        long languageId = lenguaRepository.findAll().get(0).getId();
        String adminToken = tokenPara(ADMINISTRADOR);
        String propia = "Propia " + System.nanoTime();
        long ownSuggestion = crearSugerencia(adminToken, propia);

        mockMvc.perform(patch("/api/admin/sugerencias/{id}/estado", ownSuggestion)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aprobacion(propia, languageId)))
                .andExpect(status().isConflict());

        String duplicada = "Existente " + System.nanoTime();
        long duplicateSuggestion = crearSugerencia(tokenPara(USUARIO), duplicada);
        Palabra existing = new Palabra();
        existing.setEspanol(duplicada);
        existing.setCategoria("Prueba");
        existing.setSignificado("Palabra existente");
        existing.setLengua(lenguaRepository.findById(languageId).orElseThrow());
        palabraRepository.save(existing);

        mockMvc.perform(patch("/api/admin/sugerencias/{id}/estado", duplicateSuggestion)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aprobacion(duplicada, languageId)))
                .andExpect(status().isConflict());
        assertEquals("PENDIENTE", sugerenciaRepository.findById(duplicateSuggestion).orElseThrow().getEstado());

        String incompleta = "Incompleta " + System.nanoTime();
        long incompleteSuggestion = crearSugerencia(tokenPara(USUARIO), incompleta);
        var storedSuggestion = sugerenciaRepository.findById(incompleteSuggestion).orElseThrow();
        storedSuggestion.setCategoria(null);
        sugerenciaRepository.save(storedSuggestion);
        mockMvc.perform(patch("/api/admin/sugerencias/{id}/estado", incompleteSuggestion)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"estado":"APROBADA"}
                                """))
                .andExpect(status().isBadRequest());
        assertEquals("PENDIENTE", sugerenciaRepository.findById(incompleteSuggestion).orElseThrow().getEstado());
        assertFalse(palabraRepository.existsByEspanolIgnoreCaseAndLengua_Id(incompleta, languageId));

        long rejectedSuggestion = crearSugerencia(tokenPara(USUARIO), "Rechazo " + System.nanoTime());
        mockMvc.perform(patch("/api/admin/sugerencias/{id}/estado", rejectedSuggestion)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"estado":"RECHAZADA"}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/admin/sugerencias/{id}/estado", rejectedSuggestion)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"estado":"RECHAZADA","motivoRechazo":"Traducción por verificar"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fechaRevision").isNotEmpty())
                .andExpect(jsonPath("$.motivoRechazo").value("Traducción por verificar"));

        var audit = auditoriaRepository.findAll().stream()
                .filter(a -> a.getSugerencia().getId().equals(rejectedSuggestion))
                .findFirst()
                .orElseThrow();
        assertEquals("PENDIENTE", audit.getEstadoAnterior());
        assertEquals("RECHAZADA", audit.getEstadoNuevo());
        assertEquals("Traducción por verificar", audit.getMotivoRechazo());

        mockMvc.perform(get("/api/sugerencias/mias")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenPara(USUARIO))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].motivoRechazo").value("Traducción por verificar"));
    }

    private long crearSugerencia(String token, String palabra) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/sugerencias")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "palabraSugerida":"%s",
                                  "posibleTraduccion":"traducción de prueba",
                                  "lenguaId":%d,
                                  "significado":"Significado de prueba",
                                  "ejemplo":"Ejemplo de uso",
                                  "categoria":"Cultura"
                                }
                                """.formatted(palabra, lenguaRepository.findAll().get(0).getId())))
                .andExpect(status().isOk())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    private String aprobacion(String palabra, long languageId) {
        return """
                {
                  "estado":"APROBADA",
                  "palabraSugerida":"%s",
                  "posibleTraduccion":"traducción revisada",
                  "lenguaId":%d,
                  "significado":"Significado revisado",
                  "ejemplo":"Ejemplo revisado",
                  "categoria":"Cultura"
                }
                """.formatted(palabra, languageId);
    }

    private String tokenPara(String correo) {
        return authService.login(new LoginRequest(correo, PASSWORD)).token();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
