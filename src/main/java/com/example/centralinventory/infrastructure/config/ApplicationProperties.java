package com.example.centralinventory.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("info.app")
public record ApplicationProperties(

        String name,
        String version,
        String javaVersion,
        String description,
        String encoding,
        String license

) {
}
