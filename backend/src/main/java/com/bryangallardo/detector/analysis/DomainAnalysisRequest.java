package com.bryangallardo.detector.analysis;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Solicitud de análisis. Por privacidad, la extensión envía solo el dominio
 * registrado, nunca la URL completa.
 */
public record DomainAnalysisRequest(
		@NotBlank
		@Size(max = 253)
		@Pattern(regexp = DOMAIN_PATTERN, message = "debe ser un nombre de dominio válido, por ejemplo banco-ejemplo.com")
		String domain) {

	// Etiquetas de 1 a 63 caracteres (letras, números y guiones, sin guion al inicio
	// ni al final) separadas por puntos, con al menos un punto.
	static final String DOMAIN_PATTERN = "^(?i)(?!-)[a-z0-9-]{1,63}(?<!-)(\\.(?!-)[a-z0-9-]{1,63}(?<!-))+$";
}
