package com.bryangallardo.detector.shared;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Autoriza a la extensión a llamar al API. Sin esto, el navegador bloquea las
 * respuestas de un servidor con otro origen (política CORS).
 */
@Configuration
@EnableConfigurationProperties(CorsProperties.class)
public class CorsConfig implements WebMvcConfigurer {

	private final CorsProperties properties;

	public CorsConfig(CorsProperties properties) {
		this.properties = properties;
	}

	@Override
	public void addCorsMappings(CorsRegistry registry) {
		registry.addMapping("/api/**")
				.allowedOriginPatterns(properties.allowedOriginPatterns().toArray(String[]::new))
				.allowedMethods("POST")
				.allowedHeaders("Content-Type");
	}
}
