package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.dto.CatalogoImagenResponse;
import com.diccionario.lenguamaterna.service.CatalogoImagenService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController
public class CatalogoImagenController {
    private final CatalogoImagenService service;

    public CatalogoImagenController(CatalogoImagenService service) {
        this.service = service;
    }

    // Catalogo publico: devuelve exclusivamente entidades con fotografia asociada.
    @GetMapping("/api/diccionario/catalogo/imagenes/{tipo}")
    public List<CatalogoImagenResponse> listarPublico(@PathVariable String tipo) {
        return service.listarPublico(tipo);
    }

    // Panel de carga: permite ver tambien los pueblos/regiones que aun no tienen foto.
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO')")
    @GetMapping("/api/admin/catalogo/imagenes/{tipo}")
    public List<CatalogoImagenResponse> listarAdministracion(@PathVariable String tipo) {
        return service.listarAdministracion(tipo);
    }

    @PreAuthorize("hasAnyRole('EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO')")
    @PostMapping(
        value = "/api/admin/catalogo/imagenes/{tipo}/{entidadId}",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogoImagenResponse subir(
        @PathVariable String tipo,
        @PathVariable Long entidadId,
        @RequestParam("imagen") MultipartFile imagen,
        @RequestParam(value = "descripcion", required = false) String descripcion,
        @RequestParam(value = "fuenteNombre", required = false) String fuenteNombre,
        @RequestParam(value = "fuenteUrl", required = false) String fuenteUrl
    ) {
        return service.guardar(tipo, entidadId, imagen, descripcion, fuenteNombre, fuenteUrl);
    }
}