package com.bryangallardo.detector.ratelimit;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del límite de peticiones, definida en application.properties.
 */
@ConfigurationProperties(prefix = "detector.rate-limit")
public record RateLimitProperties(int requestsPerMinute, Duration clientExpiry) {
}
