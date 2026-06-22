package com.hitster.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path audioDir = Paths.get(
                "server",
                "uploads",
                "audio").toAbsolutePath();

        String audioPath = audioDir.toUri().toString();

        registry.addResourceHandler("/audio/**")
                .addResourceLocations(audioPath);
    }
}