package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.dto.AsignarRolRequest;
import com.diccionario.lenguamaterna.dto.UsuarioCrudDtos.ActualizarUsuarioRequest;
import com.diccionario.lenguamaterna.dto.UsuarioCrudDtos.CrearUsuarioRequest;
import com.diccionario.lenguamaterna.dto.UsuarioCrudDtos.EstadoCuentaRequest;
import com.diccionario.lenguamaterna.dto.UsuarioCrudDtos.UsuarioResponse;
import com.diccionario.lenguamaterna.service.UsuarioCrudService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuariosController {

    private final UsuarioCrudService usuarioCrudService;

    public UsuariosController(
            UsuarioCrudService usuarioCrudService
    ) {
        this.usuarioCrudService = usuarioCrudService;
    }


    // CREAR USUARIO
    // Solo SUPER_USUARIO
    @PreAuthorize("hasRole('SUPER_USUARIO')")
    @PostMapping
    public ResponseEntity<UsuarioResponse> crear(
            @Valid
            @RequestBody CrearUsuarioRequest request,
            Authentication authentication
    ) {

        UsuarioResponse usuarioCreado =
                usuarioCrudService.crear(
                        request,
                        authentication.getName()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(usuarioCreado);
    }


    // LISTAR USUARIOS
    // Solo SUPER_USUARIO
    @PreAuthorize("hasRole('SUPER_USUARIO')")
    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String rol,
            @RequestParam(required = false) Boolean activo,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                usuarioCrudService.listar(
                        authentication.getName(),
                        q,
                        rol,
                        activo
                )
        );
    }


    // BUSCAR USUARIO POR ID
    // Solo SUPER_USUARIO
    @PreAuthorize("hasRole('SUPER_USUARIO')")
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> buscarPorId(
            @PathVariable Long id,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                usuarioCrudService.buscarPorId(
                        id,
                        authentication.getName()
                )
        );
    }


    // ACTUALIZAR NOMBRE, CORREO Y/O ROL
    // Solo SUPER_USUARIO
    @PreAuthorize("hasRole('SUPER_USUARIO')")
    @PatchMapping("/{id}")
    public ResponseEntity<UsuarioResponse> actualizar(
            @PathVariable Long id,
            @Valid
            @RequestBody ActualizarUsuarioRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                usuarioCrudService.actualizar(
                        id,
                        request,
                        authentication.getName()
                )
        );
    }


    // CAMBIAR SOLAMENTE EL ROL
    // Solo SUPER_USUARIO
    @PreAuthorize("hasRole('SUPER_USUARIO')")
    @PatchMapping("/{id}/rol")
    public ResponseEntity<UsuarioResponse> asignarRol(
            @PathVariable Long id,
            @Valid
            @RequestBody AsignarRolRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                usuarioCrudService.asignarRol(
                        id,
                        request,
                        authentication.getName()
                )
        );
    }

    @PreAuthorize("hasRole('SUPER_USUARIO')")
    @PatchMapping("/{id}/estado")
    public ResponseEntity<UsuarioResponse> cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody EstadoCuentaRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                usuarioCrudService.cambiarEstado(
                        id,
                        request.activo(),
                        authentication.getName()
                )
        );
    }


    // Compatibilidad: DELETE realiza una desactivación lógica y conserva los datos.
    @PreAuthorize("hasRole('SUPER_USUARIO')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id,
            Authentication authentication
    ) {

        usuarioCrudService.desactivar(
                id,
                authentication.getName()
        );

        return ResponseEntity
                .noContent()
                .build();
    }
}