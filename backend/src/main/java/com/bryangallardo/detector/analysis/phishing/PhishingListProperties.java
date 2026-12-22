package com.bryangallardo.detector.analysis.phishing;

import java.net.URI;
import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración de las listas de phishing, definida en application.properties.
 */
@ConfigurationProperties(prefix = "detector.phishing-lists")
public record PhishingListProperties(
		List<URI> urls,
		Duration connectTimeout,
		Duration readTimeout) {
}
