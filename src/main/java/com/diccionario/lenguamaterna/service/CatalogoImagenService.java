package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.CatalogoImagenResponse;
import com.diccionario.lenguamaterna.entity.CatalogoImagen;
import com.diccionario.lenguamaterna.entity.PuebloComunidad;
import com.diccionario.lenguamaterna.entity.Region;
import com.diccionario.lenguamaterna.repository.CatalogoImagenRepository;
import com.diccionario.lenguamaterna.repository.PuebloComunidadRepository;
import com.diccionario.lenguamaterna.repository.RegionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@Service
public class CatalogoImagenService {
    private static final long MAX_BYTES = 12L * 1024L * 1024L;

    private final CatalogoImagenRepository imagenRepository;
    private final PuebloComunidadRepository puebloRepository;
    private final RegionRepository regionRepository;
    private final Path imageRoot;

    public CatalogoImagenService(
        CatalogoImagenRepository imagenRepository,
        PuebloComunidadRepository puebloRepository,
        RegionRepository regionRepository,
        @Value("${app.storage.image-dir:uploads/images}") String imageDirectory
    ) {
        this.imagenRepository = imagenRepository;
        this.puebloRepository = puebloRepository;
        this.regionRepository = regionRepository;
        this.imageRoot = Paths.get(imageDirectory).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public List<CatalogoImagenResponse> listarPublico(String tipo) {
        String normalized = normalizarTipo(tipo);
        return imagenRepository.findAllByTipoOrderByNombreEntidadAsc(normalized)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    /** Imagen publicada de una entidad concreta, si existe. */
    @Transactional(readOnly = true)
    public Optional<CatalogoImagenResponse> buscar(String tipo, Long entidadId) {
        if (entidadId == null) {
            return Optional.empty();
        }
        return imagenRepository.findByTipoAndEntidadId(normalizarTipo(tipo), entidadId)
            .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<CatalogoImagenResponse> listarAdministracion(String tipo) {
        String normalized = normalizarTipo(tipo);
        List<CatalogoImagen> imagenes = imagenRepository.findAllByTipoOrderByNombreEntidadAsc(normalized);
        Map<Long, CatalogoImagen> porEntidad = new HashMap<>();
        imagenes.forEach(img -> porEntidad.put(img.getEntidadId(), img));

        if ("PUEBLO".equals(normalized)) {
            return puebloRepository.findAllByOrderByNombreAsc().stream()
                .map(p -> toAdminResponse(normalized, p.getId(), p.getNombre(), porEntidad.get(p.getId())))
                .toList();
        }

        return regionRepository.findAllByOrderByNombreAsc().stream()
            .map(r -> toAdminResponse(normalized, r.getId(), r.getNombre(), porEntidad.get(r.getId())))
            .toList();
    }

    @Transactional
    public CatalogoImagenResponse guardar(
        String tipo,
        Long entidadId,
        MultipartFile archivo,
        String descripcion,
        String fuenteNombre,
        String fuenteUrl
    ) {
        String normalized = normalizarTipo(tipo);
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona una fotografia.");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "La fotografia supera 12 MB.");
        }

        String contentType = archivo.getContentType() == null ? "" : archivo.getContentType().toLowerCase(Locale.ROOT);
        String extension = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Formato no permitido. Usa JPG, PNG, WEBP o GIF.");
        };

        validarFirmaImagen(archivo, extension);

        String nombre;
        if ("PUEBLO".equals(normalized)) {
            PuebloComunidad pueblo = puebloRepository.findById(entidadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pueblo no encontrado."));
            nombre = pueblo.getNombre();
        } else {
            Region region = regionRepository.findById(entidadId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Region no encontrada."));
            nombre = region.getNombre();
        }

        String fileName = UUID.randomUUID() + extension;
        Path directory = imageRoot.resolve(normalized.toLowerCase(Locale.ROOT)).normalize();
        Path destination = directory.resolve(fileName).normalize();
        if (!destination.startsWith(imageRoot)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ruta de almacenamiento no valida.");
        }

        try {
            Files.createDirectories(directory);
            try (var input = archivo.getInputStream()) {
                Files.copy(input, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar la fotografia.");
        }

        CatalogoImagen registro = imagenRepository.findByTipoAndEntidadId(normalized, entidadId)
            .orElseGet(CatalogoImagen::new);
        String oldFile = registro.getNombreArchivo();

        registro.setTipo(normalized);
        registro.setEntidadId(entidadId);
        registro.setNombreEntidad(nombre);
        registro.setNombreArchivo(normalized.toLowerCase(Locale.ROOT) + "/" + fileName);
        registro.setDescripcion(limpiar(descripcion));
        registro.setFuenteNombre(limpiar(fuenteNombre));
        registro.setFuenteUrl(validarUrl(fuenteUrl));

        CatalogoImagen saved;
        try {
            saved = imagenRepository.saveAndFlush(registro);
        } catch (RuntimeException ex) {
            try { Files.deleteIfExists(destination); } catch (IOException ignored) {}
            throw ex;
        }

        if (oldFile != null && !oldFile.equals(saved.getNombreArchivo())) {
            try {
                Path oldPath = imageRoot.resolve(oldFile).normalize();
                if (oldPath.startsWith(imageRoot)) Files.deleteIfExists(oldPath);
            } catch (IOException ignored) {}
        }
        return toResponse(saved);
    }

    /**
     * Comprueba los primeros bytes del archivo: el tipo MIME lo declara el
     * navegador y puede falsificarse, la firma binaria no.
     */
    private void validarFirmaImagen(MultipartFile archivo, String extension) {
        byte[] b;
        try (var input = archivo.getInputStream()) {
            b = input.readNBytes(12);
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo leer la fotografia.");
        }
        boolean valida = switch (extension) {
            case ".jpg" -> b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
            case ".png" -> b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
            case ".gif" -> b.length >= 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8';
            case ".webp" -> b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
            default -> false;
        };
        if (!valida) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "El contenido del archivo no corresponde a una imagen JPG, PNG, WEBP o GIF valida.");
        }
    }

    private String normalizarTipo(String tipo) {
        String value = tipo == null ? "" : tipo.trim().toUpperCase(Locale.ROOT);
        if (!value.equals("PUEBLO") && !value.equals("REGION")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo debe ser PUEBLO o REGION.");
        }
        return value;
    }

    private String limpiar(String value) {
        if (value == null || value.isBlank()) return null;
        String clean = value.trim();
        return clean.length() > 3000 ? clean.substring(0, 3000) : clean;
    }

    private String validarUrl(String value) {
        if (value == null || value.isBlank()) return null;
        String url = value.trim();
        if (!(url.startsWith("https://") || url.startsWith("http://")) || url.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fuente debe ser una URL HTTP o HTTPS valida.");
        }
        return url;
    }

    private CatalogoImagenResponse toAdminResponse(
        String tipo, Long id, String nombre, CatalogoImagen imagen
    ) {
        if (imagen == null) {
            return new CatalogoImagenResponse(null, tipo, id, nombre, null, null, null, null, false);
        }
        return toResponse(imagen);
    }

    private CatalogoImagenResponse toResponse(CatalogoImagen imagen) {
        return new CatalogoImagenResponse(
            imagen.getId(),
            imagen.getTipo(),
            imagen.getEntidadId(),
            imagen.getNombreEntidad(),
            "/uploads/images/" + imagen.getNombreArchivo().replace("\\", "/"),
            imagen.getDescripcion(),
            imagen.getFuenteNombre(),
            imagen.getFuenteUrl(),
            true
        );
    }
}