package com.bryangallardo.detector.analysis;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

@Service
public class DomainAnalysisService {

	public DomainAnalysisResponse analyze(String domain) {
		String normalizedDomain = normalize(domain);

		// Las fuentes externas (antigüedad del dominio, certificado y listas de
		// phishing) se agregan en las siguientes etapas.
		List<Signal> signals = List.of();

		return new DomainAnalysisResponse(normalizedDomain, signals);
	}

	private String normalize(String domain) {
		return domain.trim().toLowerCase(Locale.ROOT);
	}
}
