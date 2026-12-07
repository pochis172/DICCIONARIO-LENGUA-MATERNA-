package com.diccionario.lenguamaterna.integration;

import com.diccionario.lenguamaterna.dto.AuthDtos.LoginRequest;
import com.diccionario.lenguamaterna.entity.Departamento;
import com.diccionario.lenguamaterna.entity.Lengua;
import com.diccionario.lenguamaterna.entity.PuebloComunidad;
import com.diccionario.lenguamaterna.entity.Region;
import com.diccionario.lenguamaterna.entity.RelacionTerritorial;
import com.diccionario.lenguamaterna.entity.TipoPuebloComunidad;
import com.diccionario.lenguamaterna.repository.DepartamentoRepository;
import com.diccionario.lenguamaterna.repository.LenguaRepository;
import com.diccionario.lenguamaterna.repository.PuebloComunidadRepository;
import com.diccionario.lenguamaterna.repository.RegionRepository;
import com.diccionario.lenguamaterna.repository.RelacionTerritorialRepository;
import com.diccionario.lenguamaterna.service.AuthService;
import com.diccionario.lenguamaterna.service.CatalogoTexto;
import com.diccionario.lenguamaterna.service.DepartamentoCatalogoInitializer;
import com.diccionario.lenguamaterna.service.PuebloCatalogoInitializer;
import com.diccionario.lenguamaterna.service.RelacionTerritorialCatalogoInitializer;
import com.diccionario.lenguamaterna.service.RelacionTerritorialFuentesInitializer;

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

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CatalogoTerritorialIntegrationTest {

    private static final String ADMIN_CORREO = "kevin_administrador@diccionario.local";
    private static final String EDITOR_CORREO = "vanessa_editor@diccionario.local";
    private static final String USUARIO_CORREO = "karen_usuario@diccionario.local";
    private static final String CONTRASENA = "123456";

    @Autowired private MockMvc mockMvc;
    @Autowired private AuthService authService;
    @Autowired private RegionRepository regionRepository;
    @Autowired private DepartamentoRepository departamentoRepository;
    @Autowired private PuebloComunidadRepository puebloRepository;
    @Autowired private LenguaRepository lenguaRepository;
    @Autowired private RelacionTerritorialRepository relacionRepository;
    @Autowired private DepartamentoCatalogoInitializer departamentoInitializer;
    @Autowired private PuebloCatalogoInitializer puebloInitializer;
    @Autowired private RelacionTerritorialCatalogoInitializer relacionInitializer;
    @Autowired private RelacionTerritorialFuentesInitializer fuentesInitializer;

    // ---------------------------------------------------------------
    // REGIONES Y DEPARTAMENTOS
    // ---------------------------------------------------------------

    @Test
    void existenLasSeisRegionesNaturales() throws Exception {
        // Los modulos del diccionario no son publicos: sin sesion responde 401.
        mockMvc.perform(get("/api/diccionario/regiones-naturales"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(consultar("/api/diccionario/regiones-naturales"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(6)))
            .andExpect(jsonPath("$[*].codigo", hasItem("AMAZONIA")))
            .andExpect(jsonPath("$[*].codigo", hasItem("ANDINA")))
            .andExpect(jsonPath("$[*].codigo", hasItem("CARIBE")))
            .andExpect(jsonPath("$[*].codigo", hasItem("INSULAR")))
            .andExpect(jsonPath("$[*].codigo", hasItem("ORINOQUIA")))
            .andExpect(jsonPath("$[*].codigo", hasItem("PACIFICA")));
    }

    @Test
    void catalogoContiene32DepartamentosYBogotaComoDistritoCapital() throws Exception {
        mockMvc.perform(consultar("/api/diccionario/departamentos/catalogo"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(33)))
            .andExpect(jsonPath("$[*].codigoDane", everyItem(notNullValue())));

        List<Departamento> departamentos = departamentoRepository.findAll();
        Set<String> codigos = departamentos.stream()
            .map(Departamento::getCodigoDane).collect(Collectors.toSet());
        assertEquals(33, codigos.size(), "Los codigos DANE deben ser unicos");

        Departamento bogota = departamentoRepository.findByCodigoDane("11").orElseThrow();
        assertEquals(Departamento.TIPO_DISTRITO_CAPITAL, bogota.getTipoEntidad());
        long departamentosPropiamenteDichos = departamentos.stream()
            .filter(d -> Departamento.TIPO_DEPARTAMENTO.equals(d.getTipoEntidad()))
            .count();
        assertEquals(32, departamentosPropiamenteDichos);
        assertTrue(departamentos.stream().allMatch(d -> !d.getRegiones().isEmpty()),
            "Todo departamento debe tener al menos una region natural");
    }

    @Test
    void departamentosSeFiltranPorRegion() throws Exception {
        Region insular = regionRepository.findByCodigo("INSULAR").orElseThrow();

        mockMvc.perform(consultar("/api/diccionario/departamentos/catalogo")
                .param("regionId", insular.getId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].codigoDane").value("88"));

        mockMvc.perform(consultar("/api/diccionario/departamentos/catalogo").param("regionId", "999999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void consultaDepartamentoPorIdValidaFormatoYExistencia() throws Exception {
        Departamento putumayo = departamentoRepository.findByCodigoDane("86").orElseThrow();

        mockMvc.perform(consultar("/api/diccionario/departamentos/catalogo/{id}", putumayo.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nombre").value("Putumayo"));

        mockMvc.perform(consultar("/api/diccionario/departamentos/catalogo/999999"))
            .andExpect(status().isNotFound());

        mockMvc.perform(consultar("/api/diccionario/departamentos/catalogo/abc"))
            .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------
    // PUEBLOS Y COMUNIDADES
    // ---------------------------------------------------------------

    @Test
    void pueblosSeClasificanYPalenqueroNoEsPuebloIndigena() throws Exception {
        PuebloComunidad palenquero = buscarPueblo("Palenquero");
        PuebloComunidad creole = buscarPueblo("Creole sanandresano");
        assertEquals(TipoPuebloComunidad.COMUNIDAD_LINGUISTICA, palenquero.getTipo());
        assertEquals(TipoPuebloComunidad.COMUNIDAD_LINGUISTICA, creole.getTipo());

        mockMvc.perform(consultar("/api/diccionario/pueblos-comunidades/catalogo")
                .param("tipo", "PUEBLO_INDIGENA"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].nombre", not(hasItem("Palenquero"))))
            .andExpect(jsonPath("$[*].nombre", not(hasItem("Creole sanandresano"))))
            .andExpect(jsonPath("$[*].nombre", hasItem("Inga")));

        mockMvc.perform(consultar("/api/diccionario/pueblos-comunidades/catalogo")
                .param("tipo", "NO_EXISTE"))
            .andExpect(status().isBadRequest());

        mockMvc.perform(consultar("/api/diccionario/pueblos-comunidades/catalogo/{id}", buscarPueblo("Inga").getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tipo").value("PUEBLO_INDIGENA"))
            .andExpect(jsonPath("$.descripcionCultural", notNullValue()))
            .andExpect(jsonPath("$.fuenteUrl", notNullValue()));

        mockMvc.perform(consultar("/api/diccionario/pueblos-comunidades/catalogo/999999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void noSePermitenPueblosDuplicadosAunqueCambienLasTildes() throws Exception {
        mockMvc.perform(post("/api/admin/pueblos-comunidades")
                .header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_CORREO))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\": \"awa\"}"))
            .andExpect(status().isConflict());

        mockMvc.perform(post("/api/admin/pueblos-comunidades")
                .header(HttpHeaders.AUTHORIZATION, bearer(EDITOR_CORREO))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\": \"Pueblo nuevo de prueba\"}"))
            .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------
    // RELACIONES TERRITORIALES
    // ---------------------------------------------------------------

    @Test
    void relacionesSeConsultanPorDepartamentoPuebloLenguaYCombinadas() throws Exception {
        Departamento putumayo = departamentoRepository.findByCodigoDane("86").orElseThrow();
        Departamento narino = departamentoRepository.findByCodigoDane("52").orElseThrow();
        PuebloComunidad inga = buscarPueblo("Inga");
        Lengua lenguaInga = lenguaRepository.findByNombreIgnoreCase("Inga").orElseThrow();

        mockMvc.perform(consultar("/api/diccionario/relaciones-territoriales")
                .param("departamentoId", putumayo.getId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(5)))
            .andExpect(jsonPath("$[*].puebloComunidad", hasItem("Inga")))
            .andExpect(jsonPath("$[*].fuenteUrl", everyItem(notNullValue())));

        mockMvc.perform(consultar("/api/diccionario/relaciones-territoriales")
                .param("puebloId", inga.getId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(4)));

        mockMvc.perform(consultar("/api/diccionario/relaciones-territoriales")
                .param("lenguaId", lenguaInga.getId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(4)));

        mockMvc.perform(consultar("/api/diccionario/relaciones-territoriales")
                .param("departamentoId", narino.getId().toString())
                .param("lenguaId", lenguaInga.getId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].departamento").value("Nariño"))
            .andExpect(jsonPath("$[0].lengua").value("Inga"));

        mockMvc.perform(consultar("/api/diccionario/relaciones-territoriales")
                .param("departamentoId", putumayo.getId().toString())
                .param("puebloId", inga.getId().toString())
                .param("lenguaId", lenguaInga.getId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void filtrosConReferenciasInexistentesDevuelven404() throws Exception {
        mockMvc.perform(consultar("/api/diccionario/relaciones-territoriales").param("departamentoId", "999999"))
            .andExpect(status().isNotFound());
        mockMvc.perform(consultar("/api/diccionario/relaciones-territoriales").param("puebloId", "999999"))
            .andExpect(status().isNotFound());
        mockMvc.perform(consultar("/api/diccionario/relaciones-territoriales").param("lenguaId", "999999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void crearRelacionValidaReferenciasDuplicadosYRoles() throws Exception {
        Departamento putumayo = departamentoRepository.findByCodigoDane("86").orElseThrow();
        Departamento amazonas = departamentoRepository.findByCodigoDane("91").orElseThrow();
        PuebloComunidad inga = buscarPueblo("Inga");
        Lengua lenguaInga = lenguaRepository.findByNombreIgnoreCase("Inga").orElseThrow();

        String duplicada = cuerpo(putumayo.getId(), inga.getId(), lenguaInga.getId());
        String nueva = cuerpo(amazonas.getId(), inga.getId(), lenguaInga.getId());

        // Sin token: 401. USUARIO: 403.
        mockMvc.perform(post("/api/admin/relaciones-territoriales")
                .contentType(MediaType.APPLICATION_JSON).content(nueva))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/admin/relaciones-territoriales")
                .header(HttpHeaders.AUTHORIZATION, bearer(USUARIO_CORREO))
                .contentType(MediaType.APPLICATION_JSON).content(nueva))
            .andExpect(status().isForbidden());

        // EDITOR solo puede proponer cambios territoriales, no crearlos: 403.
        mockMvc.perform(post("/api/admin/relaciones-territoriales")
                .header(HttpHeaders.AUTHORIZATION, bearer(EDITOR_CORREO))
                .contentType(MediaType.APPLICATION_JSON).content(nueva))
            .andExpect(status().isForbidden());

        // Duplicado: 409.
        mockMvc.perform(post("/api/admin/relaciones-territoriales")
                .header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_CORREO))
                .contentType(MediaType.APPLICATION_JSON).content(duplicada))
            .andExpect(status().isConflict());

        // Referencias inexistentes: 404.
        mockMvc.perform(post("/api/admin/relaciones-territoriales")
                .header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_CORREO))
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo(999999L, inga.getId(), lenguaInga.getId())))
            .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/admin/relaciones-territoriales")
                .header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_CORREO))
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo(amazonas.getId(), 999999L, lenguaInga.getId())))
            .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/admin/relaciones-territoriales")
                .header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_CORREO))
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo(amazonas.getId(), inga.getId(), 999999L)))
            .andExpect(status().isNotFound());

        // Cuerpo incompleto: 400.
        mockMvc.perform(post("/api/admin/relaciones-territoriales")
                .header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_CORREO))
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());

        // Relacion nueva valida (dato de prueba, se revierte al terminar): 201.
        mockMvc.perform(post("/api/admin/relaciones-territoriales")
                .header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_CORREO))
                .contentType(MediaType.APPLICATION_JSON).content(nueva))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.departamento").value("Amazonas"));
    }

    // ---------------------------------------------------------------
    // INICIALIZADORES: IDEMPOTENCIA Y CAMBIOS MANUALES
    // ---------------------------------------------------------------

    @Test
    void inicializadoresSonIdempotentes() {
        long regiones = regionRepository.count();
        long departamentos = departamentoRepository.count();
        long pueblos = puebloRepository.count();
        long lenguas = lenguaRepository.count();
        long relaciones = relacionRepository.count();

        for (int i = 0; i < 2; i++) {
            DepartamentoCatalogoInitializer.Resumen resumen = departamentoInitializer.sincronizar();
            assertEquals(0, resumen.creados());
            assertEquals(0, puebloInitializer.sincronizar()[0]);
            assertEquals(0, relacionInitializer.sincronizar()[0]);
            assertEquals(0, fuentesInitializer.completar());
        }

        assertEquals(regiones, regionRepository.count());
        assertEquals(departamentos, departamentoRepository.count());
        assertEquals(pueblos, puebloRepository.count());
        assertEquals(lenguas, lenguaRepository.count());
        assertEquals(relaciones, relacionRepository.count());
    }

    @Test
    void inicializadoresNoSobrescribenCambiosManuales() {
        Region andina = regionRepository.findByCodigo("ANDINA").orElseThrow();
        Departamento putumayo = departamentoRepository.findByCodigoDane("86").orElseThrow();
        putumayo.setRegiones(new HashSet<>(Set.of(andina)));
        putumayo.setDescripcionGeografica("Descripcion editada manualmente");
        departamentoRepository.saveAndFlush(putumayo);

        PuebloComunidad palenquero = buscarPueblo("Palenquero");
        palenquero.setTipo(TipoPuebloComunidad.OTRA_COMUNIDAD_CULTURAL);
        puebloRepository.saveAndFlush(palenquero);

        RelacionTerritorial relacion = relacionRepository.findAll().get(0);
        relacion.setFuenteNombre("Fuente corregida manualmente");
        relacion.setFuenteUrl("https://ejemplo.org/fuente-corregida");
        relacionRepository.saveAndFlush(relacion);

        departamentoInitializer.sincronizar();
        puebloInitializer.sincronizar();
        relacionInitializer.sincronizar();
        fuentesInitializer.completar();

        Departamento recargado = departamentoRepository.findByCodigoDane("86").orElseThrow();
        assertEquals(Set.of("ANDINA"),
            recargado.getRegiones().stream().map(Region::getCodigo).collect(Collectors.toSet()));
        assertEquals("Descripcion editada manualmente", recargado.getDescripcionGeografica());
        assertEquals(TipoPuebloComunidad.OTRA_COMUNIDAD_CULTURAL, buscarPueblo("Palenquero").getTipo());
        RelacionTerritorial relacionRecargada = relacionRepository.findById(relacion.getId()).orElseThrow();
        assertEquals("Fuente corregida manualmente", relacionRecargada.getFuenteNombre());
        assertEquals("https://ejemplo.org/fuente-corregida", relacionRecargada.getFuenteUrl());
    }

    @Test
    void fuentesSeCompletanSoloCuandoFaltan() {
        RelacionTerritorial relacion = relacionRepository.findAll().get(0);
        relacion.setFuenteNombre(null);
        relacion.setFuenteUrl(null);
        relacionRepository.saveAndFlush(relacion);

        assertEquals(1, fuentesInitializer.completar());
        RelacionTerritorial completada = relacionRepository.findById(relacion.getId()).orElseThrow();
        assertTrue(completada.getFuenteUrl().startsWith("https://mng.mincultura.gov.co/"));
    }

    // ---------------------------------------------------------------

    private PuebloComunidad buscarPueblo(String nombre) {
        return puebloRepository.findAll().stream()
            .filter(p -> CatalogoTexto.mismoNombre(p.getNombre(), nombre))
            .findFirst()
            .orElseThrow();
    }

    private String cuerpo(Long departamentoId, Long puebloId, Long lenguaId) {
        return """
            {"departamentoId": %d, "puebloComunidadId": %d, "lenguaId": %d,
             "fuenteNombre": "Fuente de prueba", "fuenteUrl": "https://ejemplo.org/prueba"}
            """.formatted(departamentoId, puebloId, lenguaId);
    }

    /** Las consultas del diccionario requieren sesion: se usa la cuenta USUARIO (Karen). */
    private MockHttpServletRequestBuilder consultar(String url, Object... variables) {
        return get(url, variables).header(HttpHeaders.AUTHORIZATION, bearer(USUARIO_CORREO));
    }

    private String bearer(String correo) {
        return "Bearer " + authService.login(new LoginRequest(correo, CONTRASENA)).token();
    }
}
