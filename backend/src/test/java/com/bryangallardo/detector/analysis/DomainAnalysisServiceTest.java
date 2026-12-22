package com.bryangallardo.detector.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DomainAnalysisServiceTest {

	private final DomainAnalysisService service = new DomainAnalysisService();

	@Test
	@DisplayName("normaliza el dominio a minúsculas y sin espacios")
	void normalizesDomain() {
		DomainAnalysisResponse response = service.analyze("  Banco-Ejemplo.COM ");

		assertThat(response.domain()).isEqualTo("banco-ejemplo.com");
	}
}
