package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion;
import com.diccionario.lenguamaterna.service.AuditoriaContexto;
import com.diccionario.lenguamaterna.dto.DictionaryDtos.ActualizarPalabraRequest;
import com.diccionario.lenguamaterna.dto.DictionaryDtos.PalabraRequest;
import com.diccionario.lenguamaterna.dto.DictionaryDtos.PalabraResponse;
import com.diccionario.lenguamaterna.dto.UserDtos.EstadoSugerenciaRequest;
import com.diccionario.lenguamaterna.dto.UserDtos.SugerenciaResponse;
import com.diccionario.lenguamaterna.security.RolActual;
import com.diccionario.lenguamaterna.service.AdminService;
import com.diccionario.lenguamaterna.service.EditorialService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.util.StringUtils;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final Set<String> AUDIO_EXTENSIONS =
            Set.of(
                    "mp3",
                    "wav",
                    "ogg",
                    "m4a"
            );

    private final AdminService adminService;
    private final EditorialService editorialService;

    @Value("${app.storage.audio-dir:uploads/audio}")
    private String audioStorageDirectory;

    public AdminController(
            AdminService adminService,
            EditorialService editorialService
    ) {
        this.adminService = adminService;
        this.editorialService = editorialService;
    }


    // LISTAR PALABRAS
    // EDITOR, ADMINISTRADOR O SUPER_USUARIO
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO')")
    @GetMapping("/palabras")
    public ResponseEntity<List<PalabraResponse>> palabras(
            @RequestParam(required = false) String q
    ) {

        return ResponseEntity.ok(
                adminService.listarPalabras(q)
        );
    }


    // CREAR PALABRA
    // EDITOR, ADMINISTRADOR O SUPER_USUARIO
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO')")
    @PostMapping("/palabras")
    public ResponseEntity<PalabraResponse> crearPalabra(
            @Valid
            @RequestBody PalabraRequest request,
            Authentication authentication
    ) {

        PalabraResponse creada =
                adminService.crear(request);

        // EDITOR -> BORRADOR; ADMINISTRADOR/SUPER_USUARIO -> PUBLICADA.
        editorialService.registrarCreacion(
                creada.id(),
                authentication.getName(),
                RolActual.de(authentication)
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(creada);
    }


    // ACTUALIZAR PALABRA COMPLETAMENTE
    // EDITOR, ADMINISTRADOR O SUPER_USUARIO
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO')")
    @PutMapping("/palabras/{id}")
    public ResponseEntity<PalabraResponse> editarPalabra(
            @PathVariable Long id,
            @Valid
            @RequestBody PalabraRequest request,
            Authentication authentication
    ) {

        PalabraResponse editada = adminService.editar(id, request);
        editorialService.registrarModificacion(
                id, authentication.getName(), RolActual.de(authentication));
        return ResponseEntity.ok(editada);
    }


    // ACTUALIZAR PALABRA PARCIALMENTE
    // EDITOR, ADMINISTRADOR O SUPER_USUARIO
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO')")
    @PatchMapping("/palabras/{id}")
    public ResponseEntity<PalabraResponse> actualizarDatosPalabra(
            @PathVariable Long id,
            @Valid
            @RequestBody ActualizarPalabraRequest request,
            Authentication authentication
    ) {

        PalabraResponse actualizada =
                adminService.actualizarDatos(
                        id,
                        request
                );
        editorialService.registrarModificacion(
                id, authentication.getName(), RolActual.de(authentication));

        return ResponseEntity.ok(
                actualizada
        );
    }


    // ELIMINAR PALABRA
    // SOLO ADMINISTRADOR O SUPER_USUARIO
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    @DeleteMapping("/palabras/{id}")
    public ResponseEntity<Void> eliminarPalabra(
            @PathVariable Long id
    ) {

        adminService.eliminar(id);

        return ResponseEntity
                .noContent()
                .build();
    }


    // LISTAR SUGERENCIAS
    // SOLO ADMINISTRADOR O SUPER_USUARIO
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    @GetMapping("/sugerencias")
    public List<SugerenciaResponse> sugerencias() {

        return adminService.sugerencias();
    }


    // CAMBIAR ESTADO DE SUGERENCIA
    // SOLO ADMINISTRADOR O SUPER_USUARIO
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'SUPER_USUARIO')")
    @PatchMapping("/sugerencias/{id}/estado")
    public SugerenciaResponse estado(
            @PathVariable Long id,
            @Valid
            @RequestBody EstadoSugerenciaRequest request,
            Authentication authentication
    ) {

        String estadoSolicitado = request.estado() == null ? "" : request.estado().trim().toUpperCase();
        if (estadoSolicitado.startsWith("APROB")) {
            AuditoriaContexto.describir(TipoAccion.APROBACION, "Aprobación de una sugerencia");
        } else if (estadoSolicitado.startsWith("RECHAZ")) {
            AuditoriaContexto.describir(TipoAccion.RECHAZO, "Rechazo de una sugerencia");
        }

        return adminService
                .cambiarEstadoSugerencia(
                        id,
                        request,
                        authentication.getName()
                );
    }


    // SUBIR AUDIO
    // EDITOR, ADMINISTRADOR O SUPER_USUARIO
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO')")
    @PostMapping("/audio/upload")
    public Map<String, String> subirAudio(
            @RequestParam("file")
            MultipartFile file
    ) throws IOException {

        if (file.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selecciona un archivo de audio."
            );
        }

        String original =
                StringUtils.cleanPath(
                        file.getOriginalFilename() == null
                                ? "audio"
                                : file.getOriginalFilename()
                );

        String extension =
                original.contains(".")
                        ? original
                        .substring(
                                original.lastIndexOf('.') + 1
                        )
                        .toLowerCase()
                        : "";

        if (!AUDIO_EXTENSIONS.contains(extension)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Formato no permitido. Usa MP3, WAV, OGG o M4A."
            );
        }

        if (file.getSize() > 12L * 1024 * 1024) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "El audio no puede superar los 12 MB."
            );
        }

        byte[] signature;
        try (var input = file.getInputStream()) {
            signature = input.readNBytes(12);
        }
        if (!esFirmaValida(extension, signature)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El contenido del archivo no corresponde a un audio MP3, WAV, OGG o M4A válido."
            );
        }

        Path directorio = Path.of(audioStorageDirectory).toAbsolutePath().normalize();

        Files.createDirectories(
                directorio
        );

        String nombre =
                UUID.randomUUID()
                        + "."
                        + extension;

        Files.copy(
                file.getInputStream(),
                directorio.resolve(nombre),
                StandardCopyOption.REPLACE_EXISTING
        );

        return Map.of(
                "url",
                "/uploads/audio/" + nombre
        );
    }

    private boolean esFirmaValida(String extension, byte[] bytes) {
        return switch (extension) {
            case "mp3" -> empiezaCon(bytes, "ID3")
                    || (bytes.length >= 2
                    && (bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xE0) == 0xE0);
            case "wav" -> bytes.length >= 12
                    && empiezaCon(bytes, "RIFF")
                    && contieneEn(bytes, "WAVE", 8);
            case "ogg" -> empiezaCon(bytes, "OggS");
            case "m4a" -> contieneEn(bytes, "ftyp", 4);
            default -> false;
        };
    }

    private boolean empiezaCon(byte[] bytes, String signature) {
        byte[] expected = signature.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        return bytes.length >= expected.length
                && Arrays.equals(Arrays.copyOf(bytes, expected.length), expected);
    }

    private boolean contieneEn(byte[] bytes, String signature, int offset) {
        byte[] expected = signature.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        return bytes.length >= offset + expected.length
                && Arrays.equals(
                        Arrays.copyOfRange(bytes, offset, offset + expected.length),
                        expected
                );
    }
}