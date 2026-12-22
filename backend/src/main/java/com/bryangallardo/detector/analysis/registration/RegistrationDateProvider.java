package com.bryangallardo.detector.analysis.registration;

import java.time.Instant;
import java.util.Optional;

/**
 * Fuente de la fecha de registro de un dominio. El análisis depende de esta
 * interfaz y no de RDAP, así se puede probar sin red o cambiar de fuente.
 */
public interface RegistrationDateProvider {

	/**
	 * Devuelve la fecha de registro, o vacío si no se pudo obtener (TLD sin RDAP,
	 * dominio inexistente, servidor caído o lento).
	 */
	Optional<Instant> findRegistrationDate(String domain);
}
