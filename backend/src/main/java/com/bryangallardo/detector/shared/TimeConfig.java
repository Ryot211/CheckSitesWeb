package com.bryangallardo.detector.shared;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * El reloj se inyecta en lugar de llamar a Instant.now(), así los tests pueden
 * fijar la fecha y obtener siempre el mismo resultado.
 */
@Configuration
public class TimeConfig {

	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}
}
