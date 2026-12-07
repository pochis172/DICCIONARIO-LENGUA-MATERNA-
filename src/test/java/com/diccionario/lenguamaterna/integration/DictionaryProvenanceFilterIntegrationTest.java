package com.diccionario.lenguamaterna.integration;

import com.diccionario.lenguamaterna.dto.AuthDtos.LoginRequest;
import com.diccionario.lenguamaterna.entity.Lengua;
import com.diccionario.lenguamaterna.entity.Palabra;
import com.diccionario.lenguamaterna.entity.Region;
import com.diccionario.lenguamaterna.repository.LenguaRepository;
import com.diccionario.lenguamaterna.repository.PalabraRepository;
import com.diccionario.lenguamaterna.repository.RegionRepository;
import com.diccionario.lenguamaterna.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DictionaryProvenanceFilterIntegrationTest {

    private static final String USUARIO_CORREO = "karen_usuario@diccionario.local";

    @Autowired
    private AuthService authService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PalabraRepository palabraRepository;

    @Autowired
    private LenguaRepository lenguaRepository;

    @Autowired
    private RegionRepository regionRepository;

    private Region regionNorte;
    private Region regionSur;

    @BeforeEach
    void prepararPalabras() {
        var regions = regionRepository.findAllByOrderByNombreAsc();
        regionNorte = regions.get(0);
        regionSur = regions.get(1);
        Lengua lengua = lenguaRepository.findAll().get(0);

        guardar("ManzanaFiltro", "Frutas", "ComunidadUno", regionNorte, lengua);
        guardar("RioFiltro", "Naturaleza", "ComunidadDos", regionNorte, lengua);
        guardar("MontanaFiltro", "Naturaleza", "ComunidadUno", regionSur, lengua);
        guardar("PalabraAntiguaSinOrigen", "Naturaleza", null, null, lengua);
    }

    @Test
    void filtrosDeProcedenciaSeCombinanConBusquedaYCategoria()
            throws Exception {
        mockMvc.perform(consultar("/api/diccionario/palabras")
                        .param("puebloComunidad", "ComunidadUno"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(consultar("/api/diccionario/palabras")
                        .param("regionId", regionNorte.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(consultar("/api/diccionario/palabras")
                        .param("puebloComunidad", "ComunidadUno")
                        .param("regionId", regionNorte.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].espanol").value("ManzanaFiltro"));

        mockMvc.perform(consultar("/api/diccionario/palabras")
                        .param("q", "Manzana")
                        .param("categoria", "Frutas")
                        .param("puebloComunidad", "ComunidadUno")
                        .param("regionId", regionNorte.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].espanol").value("ManzanaFiltro"));
    }

    @Test
    void catalogosDeFiltroSeBasanEnDatosRegistradosYOrigenAntiguoPuedeSerNulo()
            throws Exception {
        mockMvc.perform(consultar("/api/diccionario/pueblos-comunidades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(consultar("/api/diccionario/regiones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(org.hamcrest.Matchers.greaterThan(1))));

        mockMvc.perform(consultar("/api/diccionario/palabras")
                        .param("q", "PalabraAntiguaSinOrigen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].puebloComunidad").doesNotExist())
                .andExpect(jsonPath("$[0].region").doesNotExist());
    }

    /** Las consultas del diccionario requieren sesion: se usa la cuenta USUARIO (Karen). */
    private MockHttpServletRequestBuilder consultar(String url, Object... variables) {
        return get(url, variables).header(HttpHeaders.AUTHORIZATION, bearer(USUARIO_CORREO));
    }

    private String bearer(String correo) {
        return "Bearer " + authService.login(new LoginRequest(correo, "123456")).token();
    }

    private void guardar(
            String espanol,
            String categoria,
            String comunidad,
            Region region,
            Lengua lengua
    ) {
        Palabra palabra = new Palabra();
        palabra.setEspanol(espanol);
        palabra.setCategoria(categoria);
        palabra.setSignificado("Definición de prueba");
        palabra.setLengua(lengua);
        palabra.setPuebloComunidad(comunidad);
        palabra.setRegion(region);
        palabraRepository.save(palabra);
    }
}
