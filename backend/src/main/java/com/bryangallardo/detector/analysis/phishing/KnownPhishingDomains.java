package com.bryangallardo.detector.analysis.phishing;

/**
 * Fuente de dominios confirmados como phishing. El análisis depende de esta
 * interfaz y no de una lista concreta, así se puede probar sin red.
 */
public interface KnownPhishingDomains {

	boolean isKnownPhishing(String domain);
}
