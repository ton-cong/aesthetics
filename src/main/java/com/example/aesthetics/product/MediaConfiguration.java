package com.example.aesthetics.product;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class MediaConfiguration implements WebMvcConfigurer {
    private final String uploadDir;
    public MediaConfiguration(@Value("${app.media.upload-dir}") String uploadDir) { this.uploadDir = Path.of(uploadDir).toAbsolutePath().normalize().toUri().toString(); }
    @Override public void addResourceHandlers(ResourceHandlerRegistry registry) { registry.addResourceHandler("/media/**").addResourceLocations(uploadDir); }
}
