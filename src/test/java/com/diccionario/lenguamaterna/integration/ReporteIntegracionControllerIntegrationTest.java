package com.diccionario.lenguamaterna.integration;

import com.diccionario.lenguamaterna.dto.AuthDtos.LoginRequest;
import com.diccionario.lenguamaterna.dto.ReporteMicroservicioRequest;
import com.diccionario.lenguamaterna.entity.Palabra;
import com.diccionario.lenguamaterna.repository.PalabraRepository;
import com.diccionario.lenguamaterna.service.AuthService;
import com.diccionario.lenguamaterna.service.ReporteMicroservicioClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReporteIntegracionControllerIntegrationTest {

    private static final String SUPER_USUARIO_CORREO =
            "alexis_superusuario@diccionario.local";
    private static final String ADMINISTRADOR_CORREO =
            "kevin_administrador@diccionario.local";
    private static final String EDITOR_CORREO =
            "vanessa_editor@diccionario.local";
    private static final String USUARIO_CORREO =
            "karen_usuario@diccionario.local";
    private static final String CONTRASENA = "123456";
    private static final byte[] PDF = "%PDF-1.7\ncontenido de prueba".getBytes();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private PalabraRepository palabraRepository;

    @MockitoBean
    private ReporteMicroservicioClient reporteMicroservicioClient;

    @BeforeEach
    void prepararRespuestaPdf() {
        when(reporteMicroservicioClient.generarPdf(any(ReporteMicroservicioRequest.class)))
                .thenReturn(PDF);
    }

    @Test
    void soloUsuarioPuedeGenerarReporteEnRutaAdministrativa()
            throws Exception {

        Palabra palabra = palabraRepository
                .findAllByOrderByEspanolAsc()
                .get(0);

        reporte(USUARIO_CORREO, palabra)
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=reporte-palabra-" + palabra.getId() + ".pdf"
                ))
                .andExpect(content().bytes(PDF));

        for (String correo : new String[] {
                EDITOR_CORREO,
                ADMINISTRADOR_CORREO,
                SUPER_USUARIO_CORREO
        }) {
            reporte(correo, palabra)
                    .andExpect(status().isForbidden());
        }

        verify(reporteMicroservicioClient, times(1))
                .generarPdf(any(ReporteMicroservicioRequest.class));
    }

    @Test
    void usuarioYEditorReciben403YSinTokenSeRecibe401()
            throws Exception {

        Palabra palabra = palabraRepository
                .findAllByOrderByEspanolAsc()
                .get(0);
        String path = "/api/admin/reportes/palabras/" + palabra.getId() + "/pdf";

        mockMvc.perform(get(path))
                .andExpect(status().isUnauthorized());

        for (String correo : new String[] {
                EDITOR_CORREO,
                ADMINISTRADOR_CORREO,
                SUPER_USUARIO_CORREO
        }) {
            mockMvc.perform(
                            get(path)
                                    .header(
                                            HttpHeaders.AUTHORIZATION,
                                            "Bearer " + tokenPara(correo)
                                    )
                    )
                    .andExpect(status().isForbidden());
        }

        verifyNoInteractions(reporteMicroservicioClient);
    }

    @Test
    void usuarioPuedeDescargarFichaYLosOtrosRolesNo()
            throws Exception {
        Palabra palabra = palabraRepository
                .findAllByOrderByEspanolAsc()
                .get(0);
        String path = "/api/usuario/palabras/" + palabra.getId() + "/pdf";

        mockMvc.perform(get(path))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(
                        get(path)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + tokenPara(USUARIO_CORREO)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(
                        HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.matchesPattern(
                                "attachment; filename=\"ficha-[a-z0-9-]+\\.pdf\""
                        )
                ))
                .andExpect(content().bytes(PDF));

        for (String correo : new String[] {
                EDITOR_CORREO,
                ADMINISTRADOR_CORREO,
                SUPER_USUARIO_CORREO
        }) {
            mockMvc.perform(
                            get(path)
                                    .header(
                                            HttpHeaders.AUTHORIZATION,
                                            "Bearer " + tokenPara(correo)
                                    )
                    )
                    .andExpect(status().isForbidden());
        }

        org.mockito.ArgumentCaptor<ReporteMicroservicioRequest> requestCaptor =
                forClass(ReporteMicroservicioRequest.class);
        verify(reporteMicroservicioClient).generarPdf(requestCaptor.capture());
        ReporteMicroservicioRequest request = requestCaptor.getValue();
        assertEquals(palabra.getEspanol(), request.palabra());
        assertEquals(palabra.getCategoria(), request.categoria());
        assertEquals(palabra.getSignificado(), request.significado());
        assertFalse(request.traducciones().isEmpty());
        assertFalse(request.ejemplos().isEmpty());
    }

    private ResultActions reporte(
            String correo,
            Palabra palabra
    ) throws Exception {
        return mockMvc.perform(
                get("/api/admin/reportes/palabras/{id}/pdf", palabra.getId())
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + tokenPara(correo)
                        )
        );
    }

    private String tokenPara(String correo) {
        return authService.login(
                new LoginRequest(correo, CONTRASENA)
        ).token();
    }
}
