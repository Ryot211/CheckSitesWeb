package com.bryangallardo.detector.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.bryangallardo.detector.analysis.phishing.KnownPhishingDomains;

class DomainAnalysisServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-21T12:00:00Z");
	private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
	private static final KnownPhishingDomains NO_PHISHING = domain -> false;

	private static DomainAnalysisService serviceWithRegistrationDaysAgo(long days) {
		return new DomainAnalysisService(domain -> Optional.of(NOW.minus(days, ChronoUnit.DAYS)), NO_PHISHING, FIXED_CLOCK);
	}

	@Test
	@DisplayName("normaliza el dominio a minúsculas y sin espacios")
	void normalizesDomain() {
		var service = new DomainAnalysisService(domain -> Optional.empty(), NO_PHISHING, FIXED_CLOCK);

		assertThat(service.analyze("  Banco-Ejemplo.COM ").domain()).isEqualTo("banco-ejemplo.com");
	}

	@Test
	@DisplayName("marca los dominios registrados hace menos de 30 días")
	void flagsYoungDomains() {
		var signals = serviceWithRegistrationDaysAgo(10).analyze("banco-falso.com").signals();

		assertThat(signals).extracting(Signal::id).containsExactly("young-domain");
		assertThat(signals.getFirst().weight()).isEqualTo(40);
		assertThat(signals.getFirst().message()).contains("hace 10 días");
	}

	@Test
	@DisplayName("marca con menos peso los dominios de menos de 3 meses")
	void flagsRecentDomains() {
		var signals = serviceWithRegistrationDaysAgo(60).analyze("tienda-nueva.com").signals();

		assertThat(signals).extracting(Signal::id).containsExactly("recent-domain");
		assertThat(signals.getFirst().weight()).isEqualTo(15);
	}

	@Test
	@DisplayName("respeta los límites exactos de 30 y 90 días")
	void respectsBoundaries() {
		assertThat(serviceWithRegistrationDaysAgo(29).analyze("a.com").signals())
				.extracting(Signal::id).containsExactly("young-domain");
		assertThat(serviceWithRegistrationDaysAgo(30).analyze("a.com").signals())
				.extracting(Signal::id).containsExactly("recent-domain");
		assertThat(serviceWithRegistrationDaysAgo(90).analyze("a.com").signals()).isEmpty();
	}

	@Test
	@DisplayName("no marca los dominios con más de 3 meses")
	void ignoresOldDomains() {
		assertThat(serviceWithRegistrationDaysAgo(400).analyze("banco.com").signals()).isEmpty();
	}

	@Test
	@DisplayName("no agrega señales si no se conoce la fecha de registro")
	void ignoresUnknownRegistrationDate() {
		var service = new DomainAnalysisService(domain -> Optional.empty(), NO_PHISHING, FIXED_CLOCK);

		assertThat(service.analyze("banco.ec").signals()).isEmpty();
	}

	@Test
	@DisplayName("marca con peso máximo los dominios de una lista de phishing")
	void flagsKnownPhishingDomains() {
		var service = new DomainAnalysisService(domain -> Optional.empty(),
				domain -> domain.equals("banco-falso.com"), FIXED_CLOCK);

		var signals = service.analyze("Banco-Falso.com").signals();

		assertThat(signals).extracting(Signal::id).containsExactly("known-phishing");
		assertThat(signals.getFirst().weight()).isEqualTo(100);
	}

	@Test
	@DisplayName("combina la lista de phishing con la antigüedad del dominio")
	void combinesPhishingListAndDomainAge() {
		var service = new DomainAnalysisService(domain -> Optional.of(NOW.minus(5, ChronoUnit.DAYS)),
				domain -> true, FIXED_CLOCK);

		assertThat(service.analyze("banco-falso.com").signals())
				.extracting(Signal::id).containsExactly("known-phishing", "young-domain");
	}

	@Test
	@DisplayName("describe como hoy un dominio registrado el mismo día")
	void describesSameDayRegistration() {
		var signals = serviceWithRegistrationDaysAgo(0).analyze("recien-creado.com").signals();

		assertThat(signals.getFirst().message()).contains("se registró hoy");
	}
}
