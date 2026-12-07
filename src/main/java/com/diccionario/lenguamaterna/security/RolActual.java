package com.diccionario.lenguamaterna.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.Set;

/** Utilidades para leer el rol del usuario autenticado. */
public final class RolActual {

    public static final String USUARIO = "USUARIO";
    public static final String EDITOR = "EDITOR";
    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String SUPER_USUARIO = "SUPER_USUARIO";

    private static final Set<String> EDITORIALES = Set.of(EDITOR, ADMINISTRADOR, SUPER_USUARIO);

    private RolActual() {
    }

    /** Nombre del rol sin el prefijo ROLE_, o null si no hay sesion. */
    public static String de(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .findFirst()
                .orElse(null);
    }

    public static boolean es(Authentication authentication, String rol) {
        return rol.equals(de(authentication));
    }

    /** EDITOR, ADMINISTRADOR o SUPER_USUARIO: lectura editorial (incluye borradores). */
    public static boolean esEditorial(Authentication authentication) {
        return EDITORIALES.contains(de(authentication));
    }
}
