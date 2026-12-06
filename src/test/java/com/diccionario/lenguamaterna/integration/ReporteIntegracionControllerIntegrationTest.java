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

import static org.mockito.ArgumentMatchers.any;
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
    void soloAdministradorYSuperUsuarioPuedenGenerarReportes()
            throws Exception {

        Palabra palabra = palabraRepository
                .findAllByOrderByEspanolAsc()
                .get(0);

        for (String correo : new String[] {
                ADMINISTRADOR_CORREO,
                SUPER_USUARIO_CORREO
        }) {
            reporte(correo, palabra)
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                    .andExpect(header().string(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=reporte-palabra-" + palabra.getId() + ".pdf"
                    ))
                    .andExpect(content().bytes(PDF));
        }

        verify(reporteMicroservicioClient, times(2))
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
                USUARIO_CORREO,
                EDITOR_CORREO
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
