package com.bryangallardo.detector.shared;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Orígenes que pueden llamar al API desde un navegador, definidos en
 * application.properties.
 */
@ConfigurationProperties(prefix = "detector.cors")
public record CorsProperties(List<String> allowedOriginPatterns) {
}
