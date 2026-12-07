package com.diccionario.reportes.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InternalServiceAuthFilter extends OncePerRequestFilter {

    private static final String HEALTH_PATH = "/api/reportes/health";
    private static final String TOKEN_HEADER = "X-Internal-Token";
    private static final int MIN_TOKEN_LENGTH = 32;

    private final String expectedToken;

    public InternalServiceAuthFilter(
            @Value("${reportes.internal-token:}") String expectedToken
    ) {
        this.expectedToken = expectedToken;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Todo exige token salvo GET /health. Se usa la ruta del servlet (ya
        // decodificada y sin parámetros ";...") para que variantes como
        // "/pdf;x=1" o "/%70df" no esquiven la comprobación.
        String pathInfo = request.getPathInfo();
        String path = request.getServletPath() + (pathInfo == null ? "" : pathInfo);
        return "GET".equalsIgnoreCase(request.getMethod()) && HEALTH_PATH.equals(path);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String suppliedToken = request.getHeader(TOKEN_HEADER);
        if (expectedToken == null || expectedToken.length() < MIN_TOKEN_LENGTH
                || suppliedToken == null
                || !MessageDigest.isEqual(
                        expectedToken.getBytes(StandardCharsets.UTF_8),
                        suppliedToken.getBytes(StandardCharsets.UTF_8)
                )) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "No autorizado");
            return;
        }
        filterChain.doFilter(request, response);
    }
}
