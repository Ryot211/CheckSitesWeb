package com.bryangallardo.detector.analysis.registration;

import java.net.URI;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración de las consultas RDAP, definida en application.properties.
 */
@ConfigurationProperties(prefix = "detector.rdap")
public record RdapProperties(
		URI bootstrapUrl,
		Duration connectTimeout,
		Duration readTimeout,
		Duration bootstrapTtl,
		Cache cache) {

	public record Cache(Duration foundTtl, Duration notFoundTtl, long maxSize) {
	}
}
