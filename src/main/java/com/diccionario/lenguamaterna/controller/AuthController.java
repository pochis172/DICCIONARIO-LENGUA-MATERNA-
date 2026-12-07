package com.diccionario.lenguamaterna.controller;

import com.diccionario.lenguamaterna.dto.AuthDtos.AuthResponse;
import com.diccionario.lenguamaterna.dto.AuthDtos.LoginRequest;
import com.diccionario.lenguamaterna.dto.AuthDtos.RegisterRequest;
import com.diccionario.lenguamaterna.dto.AuthDtos.UsuarioResponse;

import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Modulo;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.Resultado;
import com.diccionario.lenguamaterna.entity.AuditoriaCatalogo.TipoAccion;
import com.diccionario.lenguamaterna.security.JwtService;
import com.diccionario.lenguamaterna.service.AuditoriaService;
import com.diccionario.lenguamaterna.service.AuditoriaService.Evento;
import com.diccionario.lenguamaterna.service.AuthService;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final AuditoriaService auditoriaService;

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            AuditoriaService auditoriaService
    ) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.auditoriaService = auditoriaService;
    }


    // REGISTRO PÚBLICO
    // Devuelve usuario + token JWT
    @PostMapping("/register")
    public AuthResponse register(
            @Valid
            @RequestBody RegisterRequest request
    ) {

        try {
            AuthResponse respuesta = authService.registrar(request);
            auditar(TipoAccion.CREACION, Modulo.USUARIOS, "Registro público de una cuenta nueva",
                    "POST /api/auth/register", respuesta.correo(), respuesta.rol(), 200, null);
            return respuesta;
        } catch (ResponseStatusException ex) {
            auditar(TipoAccion.CREACION, Modulo.USUARIOS, "Intento fallido de registro público de una cuenta",
                    "POST /api/auth/register", null, null, ex.getStatusCode().value(), ex.getReason());
            throw ex;
        }
    }


    // INICIO DE SESIÓN
    // Devuelve usuario + token JWT
    @PostMapping("/login")
    public AuthResponse login(
            @Valid
            @RequestBody LoginRequest request
    ) {

        try {
            AuthResponse respuesta = authService.login(request);
            auditar(TipoAccion.INICIO_SESION, Modulo.AUTENTICACION, "Inicio de sesión",
                    "POST /api/auth/login", respuesta.correo(), respuesta.rol(), 200, null);
            return respuesta;
        } catch (ResponseStatusException ex) {
            // Se registra la cuenta intentada, nunca la contrasena.
            auditar(TipoAccion.INICIO_SESION, Modulo.AUTENTICACION, "Intento fallido de inicio de sesión",
                    "POST /api/auth/login", request.correo(), null, ex.getStatusCode().value(), ex.getReason());
            throw ex;
        }
    }

    private void auditar(TipoAccion tipo, Modulo modulo, String descripcion, String operacion,
                         String correo, String rol, int codigo, String motivo) {
        boolean exito = codigo < 400;
        auditoriaService.registrar(new Evento(tipo, modulo, descripcion,
                exito ? Resultado.EXITOSO : Resultado.FALLIDO, codigo, motivo, operacion, null,
                correo == null ? null : correo.trim(), rol));
    }


    // USUARIO ACTUAL
    // El correo se obtiene del JWT validado por Spring Security
    @GetMapping("/me")
    public UsuarioResponse me(
            Authentication authentication
    ) {

        return authService.me(
                authentication.getName()
        );
    }


    // LOGOUT EN JWT
    // Como JWT es stateless, el cliente debe eliminar el token.
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        // El filtro JWT ya valido este token; se revoca en el servidor
        // para que no pueda reutilizarse aunque alguien lo haya copiado.
        jwtService.revocar(authorization.substring(7));

        return ResponseEntity.ok(
                Map.of(
                        "mensaje",
                        "Sesión cerrada."
                )
        );
    }
}