package com.diccionario.lenguamaterna.integration;

import com.diccionario.lenguamaterna.dto.AuthDtos.LoginRequest;
import com.diccionario.lenguamaterna.dto.DictionaryDtos.AudioInput;
import com.diccionario.lenguamaterna.dto.DictionaryDtos.PalabraRequest;
import com.diccionario.lenguamaterna.dto.DictionaryDtos.TraduccionInput;
import com.diccionario.lenguamaterna.entity.Palabra;
import com.diccionario.lenguamaterna.repository.AudioRepository;
import com.diccionario.lenguamaterna.repository.LenguaRepository;
import com.diccionario.lenguamaterna.repository.PalabraRepository;
import com.diccionario.lenguamaterna.repository.RegionRepository;
import com.diccionario.lenguamaterna.service.AuthService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AudioPronunciacionControllerIntegrationTest {

    private static final String ADMIN_CORREO = "kevin_administrador@diccionario.local";
    private static final String SUPER_CORREO = "alexis_superusuario@diccionario.local";
    private static final String EDITOR_CORREO = "vanessa_editor@diccionario.local";
    private static final String USUARIO_CORREO = "karen_usuario@diccionario.local";
    private static final String PASSWORD = "123456";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private LenguaRepository lenguaRepository;

    @Autowired
    private RegionRepository regionRepository;

    @Autowired
    private PalabraRepository palabraRepository;

    @Autowired
    private AudioRepository audioRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.storage.audio-dir}")
    private String audioStorageDirectory;

    private final List<Path> uploadedFiles = new ArrayList<>();

    @AfterEach
    void eliminarArchivosSubidosPorLaPrueba() throws IOException {
        for (Path uploadedFile : uploadedFiles) {
            Files.deleteIfExists(uploadedFile);
        }
    }

    @Test
    void editorAdministradorYSuperUsuarioPuedenSubirYUsuarioNo()
            throws Exception {
        String uploadUrl = "/api/admin/audio/upload";

        mockMvc.perform(multipart(uploadUrl).file(wavUpload()))
                .andExpect(status().isUnauthorized());

        for (String correo : List.of(EDITOR_CORREO, ADMIN_CORREO, SUPER_CORREO)) {
            String url = subirAudio(correo);
            assertTrue(Files.exists(archivoSubido(url)));
        }

        mockMvc.perform(multipart(uploadUrl)
                        .file(wavUpload())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPara(USUARIO_CORREO)))
                .andExpect(status().isForbidden());
    }

    @Test
    void rechazaExtensionContenidoInvalidoYArchivosMayoresAlLimite()
            throws Exception {
        String token = tokenPara(EDITOR_CORREO);

        mockMvc.perform(multipart("/api/admin/audio/upload")
                        .file(new MockMultipartFile(
                                "file", "audio.txt", "text/plain", wavBytes()
                        ))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest());

        mockMvc.perform(multipart("/api/admin/audio/upload")
                        .file(new MockMultipartFile(
                                "file", "audio.mp3", "audio/mpeg", "no es audio".getBytes(StandardCharsets.UTF_8)
                        ))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest());

        mockMvc.perform(multipart("/api/admin/audio/upload")
                        .file(new MockMultipartFile(
                                "file",
                                "grande.wav",
                                "audio/wav",
                                new byte[12 * 1024 * 1024 + 1]
                        ))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isPayloadTooLarge());
    }

    @Test
    void noPermiteAsociarRutasLocalesOUrlsDeAudioArbitrarias()
            throws Exception {
        Long lenguaId = lenguaRepository.findAll().get(0).getId();
        PalabraRequest request = new PalabraRequest(
                "PalabraConRutaNoPermitida",
                "Pruebas",
                "Significado de prueba",
                lenguaId,
                null,
                null,
                List.of(new TraduccionInput("Traducción de prueba", lenguaId)),
                List.of(),
                List.of(new AudioInput("file:///C:/audio.mp3", "pronunciación"))
        );

        mockMvc.perform(post("/api/admin/palabras")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPara(EDITOR_CORREO))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void audioSeAsociaALaPalabraYSeSirvePublicamente()
            throws Exception {
        String url = subirAudio(EDITOR_CORREO);
        Long lenguaId = lenguaRepository.findAll().get(0).getId();
        Long regionId = regionRepository.findAllByOrderByNombreAsc().get(0).getId();
        PalabraRequest request = new PalabraRequest(
                "PalabraAudioIntegracion",
                "Pruebas",
                "Significado de prueba",
                lenguaId,
                "Comunidad de prueba",
                regionId,
                List.of(new TraduccionInput("Traducción de prueba", lenguaId)),
                List.of("Ejemplo de prueba"),
                List.of(new AudioInput(url, "pronunciación"))
        );

        String response = mockMvc.perform(post("/api/admin/palabras")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPara(EDITOR_CORREO))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.puebloComunidad").value("Comunidad de prueba"))
                .andExpect(jsonPath("$.regionId").value(regionId))
                .andExpect(jsonPath("$.audios[0].urlAudio").value(url))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode created = objectMapper.readTree(response);
        long wordId = created.get("id").asLong();
        assertEquals(1, audioRepository.findByPalabraIdOrderByIdAsc(wordId).size());

        String replacementUrl = subirAudio(EDITOR_CORREO);
        PalabraRequest replacementRequest = new PalabraRequest(
                request.espanol(),
                request.categoria(),
                request.significado(),
                lenguaId,
                request.puebloComunidad(),
                request.regionId(),
                request.traducciones(),
                request.ejemplos(),
                List.of(new AudioInput(replacementUrl, "pronunciación"))
        );
        mockMvc.perform(put("/api/admin/palabras/{id}", wordId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPara(EDITOR_CORREO))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(replacementRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.audios", hasSize(1)))
                .andExpect(jsonPath("$.audios[0].urlAudio").value(replacementUrl));
        assertEquals(1, audioRepository.findByPalabraIdOrderByIdAsc(wordId).size());

        mockMvc.perform(get("/api/diccionario/palabras/{id}", wordId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPara(EDITOR_CORREO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puebloComunidad").value("Comunidad de prueba"))
                .andExpect(jsonPath("$.region").isNotEmpty())
                .andExpect(jsonPath("$.audios[0].urlAudio").value(replacementUrl));

        byte[] stored = mockMvc.perform(get(replacementUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.valueOf("audio/x-wav")))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        assertArrayEquals(wavBytes(), stored);
    }

    private String subirAudio(String correo) throws Exception {
        String response = mockMvc.perform(multipart("/api/admin/audio/upload")
                        .file(wavUpload())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPara(correo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String url = objectMapper.readTree(response).get("url").asText();
        uploadedFiles.add(archivoSubido(url));
        return url;
    }

    private Path archivoSubido(String url) {
        String name = url.substring(url.lastIndexOf('/') + 1);
        return Path.of(audioStorageDirectory).toAbsolutePath().normalize().resolve(name);
    }

    private String tokenPara(String correo) {
        return authService.login(new LoginRequest(correo, PASSWORD)).token();
    }

    private MockMultipartFile wavUpload() {
        return new MockMultipartFile("file", "pronunciacion.wav", "audio/wav", wavBytes());
    }

    private static byte[] wavBytes() {
        byte[] data = new byte[800];
        java.util.Arrays.fill(data, (byte) 0x80);
        ByteBuffer wav = ByteBuffer.allocate(44 + data.length).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(StandardCharsets.US_ASCII));
        wav.putInt(wav.capacity() - 8);
        wav.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII));
        wav.putInt(16);
        wav.putShort((short) 1);
        wav.putShort((short) 1);
        wav.putInt(8000);
        wav.putInt(8000);
        wav.putShort((short) 1);
        wav.putShort((short) 8);
        wav.put("data".getBytes(StandardCharsets.US_ASCII));
        wav.putInt(data.length);
        wav.put(data);
        return wav.array();
    }
}
