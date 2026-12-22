package com.bryangallardo.detector.analysis;

import java.util.List;

/**
 * Resultado del análisis: el dominio normalizado y las señales encontradas.
 * El puntaje lo calcula la extensión, sumando estas señales a las suyas.
 */
public record DomainAnalysisResponse(String domain, List<Signal> signals) {
}
