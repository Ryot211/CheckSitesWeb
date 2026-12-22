package com.bryangallardo.detector.analysis;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/domains")
@Tag(name = "Análisis de dominios")
public class DomainAnalysisController {

	private final DomainAnalysisService domainAnalysisService;

	public DomainAnalysisController(DomainAnalysisService domainAnalysisService) {
		this.domainAnalysisService = domainAnalysisService;
	}

	@PostMapping("/analysis")
	@Operation(summary = "Analiza un dominio y devuelve las señales de riesgo encontradas")
	public DomainAnalysisResponse analyze(@Valid @RequestBody DomainAnalysisRequest request) {
		return domainAnalysisService.analyze(request.domain());
	}
}
