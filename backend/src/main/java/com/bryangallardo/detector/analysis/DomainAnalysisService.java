package com.bryangallardo.detector.analysis;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.bryangallardo.detector.analysis.phishing.KnownPhishingDomains;
import com.bryangallardo.detector.analysis.registration.RegistrationDateProvider;

@Service
public class DomainAnalysisService {

	// La mayoría de los sitios de phishing se usan durante sus primeras semanas.
	private static final long YOUNG_DOMAIN_MAX_DAYS = 30;
	private static final long RECENT_DOMAIN_MAX_DAYS = 90;

	private final RegistrationDateProvider registrationDateProvider;
	private final KnownPhishingDomains knownPhishingDomains;
	private final Clock clock;

	public DomainAnalysisService(RegistrationDateProvider registrationDateProvider,
			KnownPhishingDomains knownPhishingDomains, Clock clock) {
		this.registrationDateProvider = registrationDateProvider;
		this.knownPhishingDomains = knownPhishingDomains;
		this.clock = clock;
	}

	public DomainAnalysisResponse analyze(String domain) {
		String normalizedDomain = normalize(domain);

		List<Signal> signals = new ArrayList<>();

		if (knownPhishingDomains.isKnownPhishing(normalizedDomain)) {
			signals.add(new Signal("known-phishing", 100,
					"El dominio figura en una lista pública de sitios de phishing confirmados."));
		}

		registrationDateProvider.findRegistrationDate(normalizedDomain)
				.flatMap(this::domainAgeSignal)
				.ifPresent(signals::add);

		return new DomainAnalysisResponse(normalizedDomain, signals);
	}

	private Optional<Signal> domainAgeSignal(Instant registrationDate) {
		long ageInDays = Duration.between(registrationDate, clock.instant()).toDays();

		if (ageInDays < YOUNG_DOMAIN_MAX_DAYS) {
			return Optional.of(new Signal("young-domain", 40,
					"El dominio se registró " + describeAge(ageInDays) + ", algo muy común en sitios fraudulentos."));
		}
		if (ageInDays < RECENT_DOMAIN_MAX_DAYS) {
			return Optional.of(new Signal("recent-domain", 15,
					"El dominio se registró " + describeAge(ageInDays) + ", hace menos de 3 meses."));
		}
		return Optional.empty();
	}

	private static String describeAge(long ageInDays) {
		if (ageInDays <= 0) {
			return "hoy";
		}
		return ageInDays == 1 ? "hace 1 día" : "hace " + ageInDays + " días";
	}

	private static String normalize(String domain) {
		return domain.trim().toLowerCase(Locale.ROOT);
	}
}
