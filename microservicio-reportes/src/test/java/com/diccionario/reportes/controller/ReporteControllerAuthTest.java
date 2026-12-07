package com.diccionario.reportes.controller;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "reportes.internal-token=test-token-for-internal-report-service-32chars")
@AutoConfigureMockMvc
class ReporteControllerAuthTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String REQUEST = """
            {
              "palabra": "Montaña",
              "categoria": "Naturaleza",
              "significado": "Elevación natural.",
              "lengua": "Quechua",
              "familiaLinguistica": "Quechua",
              "regionLengua": "Andes",
              "puebloComunidad": null,
              "region": null,
              "traducciones": [
                {"lengua": "Quechua", "traduccion": "Urku"}
              ],
              "ejemplos": ["Urku hatunmi."]
            }
            """;

    @Test
    void rechazaSolicitudesSinTokenInterno() throws Exception {
        mockMvc.perform(post("/api/reportes/pdf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void variantesDeRutaNoEsquivanElToken() throws Exception {
        for (String ruta : new String[]{"/api/reportes/pdf;x=1", "/api/reportes/%70df"}) {
            mockMvc.perform(post(java.net.URI.create(ruta))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(REQUEST))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void rechazaTokensInternosIncorrectos() throws Exception {
        mockMvc.perform(post("/api/reportes/pdf")
                        .header("X-Internal-Token", "incorrecto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenInternoValidoPermiteGenerarPdf() throws Exception {
        mockMvc.perform(post("/api/reportes/pdf")
                        .header("X-Internal-Token", "test-token-for-internal-report-service-32chars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_PDF)
                        .content(REQUEST))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(result -> org.junit.jupiter.api.Assertions.assertTrue(
                        result.getResponse().getContentAsByteArray().length > 5
                ));
    }

    @Test
    void endpointHealthSigueDisponibleSinToken() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/reportes/health"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }
}
