package com.bryangallardo.detector.analysis.registration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CachingRegistrationDateProviderTest {

	private static final Instant REGISTRATION = Instant.parse("2020-01-01T00:00:00Z");

	// Reloj manual para el caché: el test decide cuánto tiempo "pasa".
	private final AtomicLong nanos = new AtomicLong();
	private final AtomicInteger calls = new AtomicInteger();

	private CachingRegistrationDateProvider cachingProvider(Optional<Instant> answer) {
		RegistrationDateProvider delegate = domain -> {
			calls.incrementAndGet();
			return answer;
		};
		return new CachingRegistrationDateProvider(delegate, Duration.ofHours(24), Duration.ofHours(1), 100,
				nanos::get);
	}

	private void advance(Duration duration) {
		nanos.addAndGet(duration.toNanos());
	}

	@Test
	@DisplayName("consulta la fuente una sola vez para el mismo dominio")
	void queriesSourceOncePerDomain() {
		var provider = cachingProvider(Optional.of(REGISTRATION));

		provider.findRegistrationDate("banco.com");
		provider.findRegistrationDate("banco.com");

		assertThat(calls).hasValue(1);
		assertThat(provider.findRegistrationDate("banco.com")).contains(REGISTRATION);
	}

	@Test
	@DisplayName("consulta la fuente para cada dominio distinto")
	void queriesSourceForEachDomain() {
		var provider = cachingProvider(Optional.of(REGISTRATION));

		provider.findRegistrationDate("uno.com");
		provider.findRegistrationDate("dos.com");

		assertThat(calls).hasValue(2);
	}

	@Test
	@DisplayName("guarda una fecha encontrada durante 24 horas")
	void keepsFoundDatesForADay() {
		var provider = cachingProvider(Optional.of(REGISTRATION));
		provider.findRegistrationDate("banco.com");

		advance(Duration.ofHours(23));
		provider.findRegistrationDate("banco.com");
		assertThat(calls).hasValue(1);

		advance(Duration.ofHours(2));
		provider.findRegistrationDate("banco.com");
		assertThat(calls).hasValue(2);
	}

	@Test
	@DisplayName("reintenta antes cuando la fuente no respondió")
	void retriesUnknownDatesSooner() {
		var provider = cachingProvider(Optional.empty());
		provider.findRegistrationDate("sin-rdap.com");

		advance(Duration.ofMinutes(59));
		provider.findRegistrationDate("sin-rdap.com");
		assertThat(calls).hasValue(1);

		advance(Duration.ofMinutes(2));
		provider.findRegistrationDate("sin-rdap.com");
		assertThat(calls).hasValue(2);
	}
}
