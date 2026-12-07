package com.diccionario.lenguamaterna.service;

import com.diccionario.lenguamaterna.dto.DictionaryDtos.*;
import com.diccionario.lenguamaterna.entity.*;
import com.diccionario.lenguamaterna.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class DictionaryService {
    private final PalabraRepository palabraRepository;
    private final TraduccionRepository traduccionRepository;
    private final EjemploRepository ejemploRepository;
    private final AudioRepository audioRepository;
    private final LenguaRepository lenguaRepository;
    private final RegionRepository regionRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialRepository historialRepository;
    private final FavoritoRepository favoritoRepository;

    public DictionaryService(PalabraRepository palabraRepository, TraduccionRepository traduccionRepository,
                             EjemploRepository ejemploRepository, AudioRepository audioRepository,
                             LenguaRepository lenguaRepository, RegionRepository regionRepository,
                             UsuarioRepository usuarioRepository,
                             HistorialRepository historialRepository, FavoritoRepository favoritoRepository) {
        this.palabraRepository = palabraRepository;
        this.traduccionRepository = traduccionRepository;
        this.ejemploRepository = ejemploRepository;
        this.audioRepository = audioRepository;
        this.lenguaRepository = lenguaRepository;
        this.regionRepository = regionRepository;
        this.usuarioRepository = usuarioRepository;
        this.historialRepository = historialRepository;
        this.favoritoRepository = favoritoRepository;
    }

    @Transactional
    public List<PalabraResponse> buscar(String q, Long lenguaId, Long usuarioId) {
        return buscar(q, lenguaId, null, null, null, usuarioId);
    }

    @Transactional
    public List<PalabraResponse> buscar(
            String q,
            Long lenguaId,
            String categoria,
            String puebloComunidad,
            Long regionId,
            Long usuarioId
    ) {
        String consulta = q == null ? "" : q.trim();
        if (consulta.isBlank() && categoria == null && puebloComunidad == null && regionId == null) {
            return List.of();
        }
        List<Palabra> resultados = palabraRepository.filtrar(
                consulta,
                lenguaId,
                limpiar(categoria),
                limpiar(puebloComunidad),
                regionId
        );
        if (usuarioId != null && !resultados.isEmpty()) {
            registrarHistorial(usuarioId, resultados.get(0));
        }
        return resultados.stream().map(p -> toResponse(p, usuarioId)).toList();
    }

    @Transactional(readOnly = true)
    public List<PalabraResponse> listar(String q, String categoria, Long usuarioId) {
        return listar(q, categoria, null, null, null, usuarioId);
    }

    @Transactional(readOnly = true)
    public List<PalabraResponse> listar(
            String q,
            String categoria,
            Long lenguaId,
            String puebloComunidad,
            Long regionId,
            Long usuarioId
    ) {
        List<Palabra> palabras;
        boolean hasFilters = (q != null && !q.isBlank())
                || (categoria != null && !categoria.isBlank())
                || lenguaId != null
                || (puebloComunidad != null && !puebloComunidad.isBlank())
                || regionId != null;
        if (!hasFilters) {
            palabras = palabraRepository.ultimasPublicadas();
        } else {
            palabras = palabraRepository.filtrar(
                    q == null ? null : q.trim(),
                    lenguaId,
                    limpiar(categoria),
                    limpiar(puebloComunidad),
                    regionId
            );
        }
        return palabras.stream().map(p -> toResponse(p, usuarioId)).toList();
    }

    @Transactional(readOnly = true)
    public PalabraResponse obtener(Long id, Long usuarioId) {
        return obtener(id, usuarioId, false);
    }

    /**
     * @param incluirNoPublicadas true solo para roles editoriales (EDITOR,
     *        ADMINISTRADOR, SUPER_USUARIO), que necesitan leer borradores.
     */
    @Transactional(readOnly = true)
    public PalabraResponse obtener(Long id, Long usuarioId, boolean incluirNoPublicadas) {
        Palabra palabra = palabraRepository.findById(id)
                .filter(p -> incluirNoPublicadas || p.estaPublicada())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Palabra no encontrada."));
        return toResponse(palabra, usuarioId);
    }

    @Transactional(readOnly = true)
    public List<String> categorias() {
        return palabraRepository.listarCategorias();
    }

    @Transactional(readOnly = true)
    public List<LenguaResponse> lenguas() {
        return lenguaRepository.findAll().stream()
                .map(l -> new LenguaResponse(l.getId(), l.getNombre(), l.getRegion().getNombre(), l.getFamiliaLinguistica()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RegionResponse> regiones() {
        return regionRepository.findAllByOrderByNombreAsc().stream()
                .map(region -> new RegionResponse(region.getId(), region.getNombre()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> pueblosComunidad() {
        return palabraRepository.listarPueblosComunidad();
    }

    @Transactional(readOnly = true)
    public PalabraResponse toResponse(Palabra palabra, Long usuarioId) {
        List<TraduccionResponse> traducciones = traduccionRepository.findByPalabraIdOrderByIdAsc(palabra.getId()).stream()
                .map(t -> new TraduccionResponse(t.getId(), t.getTraduccion(), t.getLengua().getId(), t.getLengua().getNombre()))
                .toList();
        List<String> ejemplos = ejemploRepository.findByPalabraIdOrderByIdAsc(palabra.getId()).stream()
                .map(Ejemplo::getEjemplo).toList();
        List<AudioResponse> audios = audioRepository.findByPalabraIdOrderByIdAsc(palabra.getId()).stream()
                .map(a -> new AudioResponse(a.getId(), a.getUrlAudio(), a.getTipo())).toList();
        boolean favorito = usuarioId != null && favoritoRepository.existsByUsuarioIdAndPalabraId(usuarioId, palabra.getId());
        Lengua l = palabra.getLengua();
        return new PalabraResponse(
                palabra.getId(), palabra.getEspanol(), palabra.getCategoria(), palabra.getSignificado(),
                new LenguaResponse(l.getId(), l.getNombre(), l.getRegion().getNombre(), l.getFamiliaLinguistica()),
                traducciones, ejemplos, audios,
                palabra.getPuebloComunidad(),
                palabra.getRegion() == null ? null : palabra.getRegion().getId(),
                palabra.getRegion() == null ? null : palabra.getRegion().getNombre(),
                favorito
        );
    }

    private String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private void registrarHistorial(Long usuarioId, Palabra palabra) {
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null) return;
        Historial historial = new Historial();
        historial.setUsuario(usuario);
        historial.setPalabra(palabra);
        historial.setFecha(LocalDateTime.now());
        historialRepository.save(historial);
    }
}
