package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.dto.FichaPalabraDtos.DocumentacionPalabraRequest;
import com.diccionario.lenguamaterna.dto.FichaPalabraDtos.FichaPalabraResponse;
import com.diccionario.lenguamaterna.security.RolActual;
import com.diccionario.lenguamaterna.service.EditorialService;
import com.diccionario.lenguamaterna.service.FichaPalabraService;
import com.diccionario.lenguamaterna.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class FichaPalabraController {

    private final FichaPalabraService fichaService;
    private final UserService userService;
    private final EditorialService editorialService;

    public FichaPalabraController(
            FichaPalabraService fichaService,
            UserService userService,
            EditorialService editorialService
    ) {
        this.fichaService = fichaService;
        this.userService = userService;
        this.editorialService = editorialService;
    }

    // CONSULTA PUBLICA: ficha completa de la palabra con su contexto territorial.
    @GetMapping("/api/diccionario/palabras/{id}/ficha")
    public FichaPalabraResponse ficha(@PathVariable Long id, Authentication authentication) {
        Long usuarioId = null;
        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                && RolActual.es(authentication, RolActual.USUARIO)) {
            usuarioId = userService.obtenerIdPorCorreo(authentication.getName());
        }
        return fichaService.ficha(id, usuarioId, RolActual.esEditorial(authentication));
    }

    // DOCUMENTACION EDITORIAL: informacion cultural y fuente de la palabra.
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO')")
    @PatchMapping("/api/admin/palabras/{id}/documentacion")
    public FichaPalabraResponse documentar(
            @PathVariable Long id,
            @Valid @RequestBody DocumentacionPalabraRequest request,
            Authentication authentication
    ) {
        FichaPalabraResponse ficha = fichaService.documentar(id, request);
        editorialService.registrarModificacion(id, authentication.getName(), RolActual.de(authentication));
        return ficha;
    }
}
