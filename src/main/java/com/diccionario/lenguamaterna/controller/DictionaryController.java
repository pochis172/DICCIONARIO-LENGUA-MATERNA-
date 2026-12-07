package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.dto.DictionaryDtos.LenguaResponse;
import com.diccionario.lenguamaterna.dto.DictionaryDtos.PalabraResponse;
import com.diccionario.lenguamaterna.dto.DictionaryDtos.RegionResponse;
import com.diccionario.lenguamaterna.security.RolActual;
import com.diccionario.lenguamaterna.service.DictionaryService;
import com.diccionario.lenguamaterna.service.UserService;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/diccionario")
public class DictionaryController {

    private final DictionaryService dictionaryService;
    private final UserService userService;

    public DictionaryController(
            DictionaryService dictionaryService,
            UserService userService
    ) {
        this.dictionaryService = dictionaryService;
        this.userService = userService;
    }


    // BUSCAR PALABRAS
    // Ruta publica
    @GetMapping("/buscar")
    public List<PalabraResponse> buscar(
            @RequestParam String q,
            @RequestParam(required = false) Long lenguaId,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String puebloComunidad,
            @RequestParam(required = false) Long regionId,
            Authentication authentication
    ) {

        Long usuarioId =
                obtenerUsuarioIdOpcional(authentication);

        if (categoria == null && puebloComunidad == null && regionId == null) {
            return dictionaryService.buscar(q, lenguaId, usuarioId);
        }
        return dictionaryService.buscar(q, lenguaId, categoria, puebloComunidad, regionId, usuarioId);
    }

    public List<PalabraResponse> buscar(
            String q,
            Long lenguaId,
            Authentication authentication
    ) {
        Long usuarioId = obtenerUsuarioIdOpcional(authentication);
        return dictionaryService.buscar(q, lenguaId, usuarioId);
    }


    // LISTAR PALABRAS
    // Ruta publica
    @GetMapping("/palabras")
    public List<PalabraResponse> palabras(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) Long lenguaId,
            @RequestParam(required = false) String puebloComunidad,
            @RequestParam(required = false) Long regionId,
            Authentication authentication
    ) {

        Long usuarioId =
                obtenerUsuarioIdOpcional(authentication);

        return dictionaryService.listar(
                q, categoria, lenguaId, puebloComunidad, regionId, usuarioId
        );
    }


    // OBTENER UNA PALABRA
    // Ruta publica
    @GetMapping("/palabras/{id}")
    public PalabraResponse palabra(
            @PathVariable Long id,
            Authentication authentication
    ) {

        Long usuarioId =
                obtenerUsuarioIdOpcional(authentication);

        return dictionaryService.obtener(
                id,
                usuarioId,
                RolActual.esEditorial(authentication)
        );
    }


    // LISTAR CATEGORIAS
    // Ruta publica
    @GetMapping("/categorias")
    public List<String> categorias() {

        return dictionaryService.categorias();
    }


    // LISTAR LENGUAS
    // Ruta publica
    @GetMapping("/lenguas")
    public List<LenguaResponse> lenguas() {

        return dictionaryService.lenguas();
    }

    @GetMapping("/regiones")
    public List<RegionResponse> regiones() {
        return dictionaryService.regiones();
    }

    @GetMapping("/pueblos-comunidades")
    public List<String> pueblosComunidad() {
        return dictionaryService.pueblosComunidad();
    }


    // OBTENER USUARIO DESDE JWT
    // Historial y favoritos son recursos personales del rol USUARIO:
    // para los demas roles no se registran ni se consultan.
    private Long obtenerUsuarioIdOpcional(
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken
                || !RolActual.es(authentication, RolActual.USUARIO)) {

            return null;
        }

        return userService.obtenerIdPorCorreo(
                authentication.getName()
        );
    }
}