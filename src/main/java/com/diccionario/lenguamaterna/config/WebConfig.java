package com.diccionario.lenguamaterna.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.storage.audio-dir:uploads/audio}")
    private String audioStorageDirectory;

    @Value("${app.storage.image-dir:uploads/images}")
    private String imageStorageDirectory;

    private final AuditoriaInterceptor auditoriaInterceptor;

    public WebConfig(AuditoriaInterceptor auditoriaInterceptor) {
        this.auditoriaInterceptor = auditoriaInterceptor;
    }

    // Auditoria automatica de las operaciones de la API.
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(auditoriaInterceptor).addPathPatterns("/api/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registerDirectory(registry, "/uploads/audio/**", audioStorageDirectory);
        registerDirectory(registry, "/uploads/images/**", imageStorageDirectory);
    }

    private void registerDirectory(
            ResourceHandlerRegistry registry,
            String urlPattern,
            String directory
    ) {
        String location = Path.of(directory)
                .toAbsolutePath()
                .normalize()
                .toUri()
                .toString();

        if (!location.endsWith("/")) {
            location += "/";
        }

        registry.addResourceHandler(urlPattern)
                .addResourceLocations(location);
    }
}
