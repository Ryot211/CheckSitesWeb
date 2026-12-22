package com.bryangallardo.detector.analysis.registration;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Obtiene la fecha de registro con RDAP (RFC 9083). Cada TLD tiene su propio
 * servidor: la IANA publica cuál corresponde a cada uno en un archivo de
 * bootstrap (RFC 9224), que se guarda en memoria para no descargarlo siempre.
 */
@Component
public class RdapRegistrationDateProvider implements RegistrationDateProvider {

	private static final Logger log = LoggerFactory.getLogger(RdapRegistrationDateProvider.class);
	private static final String REGISTRATION_EVENT = "registration";

	private final RestClient restClient;
	private final RdapProperties properties;
	private final Clock clock;

	private Map<String, String> serversByTld = Map.of();
	private Instant bootstrapLoadedAt = Instant.MIN;

	public RdapRegistrationDateProvider(@Qualifier("rdapRestClient") RestClient rdapRestClient,
			RdapProperties properties, Clock clock) {
		this.restClient = rdapRestClient;
		this.properties = properties;
		this.clock = clock;
	}

	@Override
	public Optional<Instant> findRegistrationDate(String domain) {
		try {
			String server = serversByTld().get(tldOf(domain));
			if (server == null) {
				log.debug("El TLD de {} no tiene servidor RDAP", domain);
				return Optional.empty();
			}

			RdapDomain response = restClient.get()
					.uri(server + "domain/{domain}", domain)
					.retrieve()
					.body(RdapDomain.class);

			return registrationDateOf(response);
		}
		catch (HttpClientErrorException.NotFound exception) {
			// Un 404 es una respuesta normal: el dominio no está registrado.
			log.debug("RDAP no encontró el dominio {}", domain);
			return Optional.empty();
		}
		catch (RestClientException exception) {
			log.warn("No se pudo consultar RDAP para {}: {}", domain, exception.getMessage());
			return Optional.empty();
		}
	}

	private synchronized Map<String, String> serversByTld() {
		Instant now = clock.instant();
		if (bootstrapLoadedAt.plus(properties.bootstrapTtl()).isAfter(now)) {
			return serversByTld;
		}

		RdapBootstrap bootstrap = restClient.get()
				.uri(properties.bootstrapUrl())
				.retrieve()
				.body(RdapBootstrap.class);

		serversByTld = indexByTld(bootstrap);
		bootstrapLoadedAt = now;
		return serversByTld;
	}

	// Cada servicio del bootstrap es [[tld, tld, ...], [url, url, ...]].
	private static Map<String, String> indexByTld(RdapBootstrap bootstrap) {
		Map<String, String> index = new HashMap<>();
		if (bootstrap == null || bootstrap.services() == null) {
			return index;
		}

		for (List<List<String>> service : bootstrap.services()) {
			if (service.size() < 2 || service.get(1).isEmpty()) {
				continue;
			}
			String server = withTrailingSlash(service.get(1).getFirst());
			for (String tld : service.get(0)) {
				index.put(tld.toLowerCase(), server);
			}
		}
		return index;
	}

	private static Optional<Instant> registrationDateOf(RdapDomain domain) {
		if (domain == null || domain.events() == null) {
			return Optional.empty();
		}
		return domain.events().stream()
				.filter(event -> REGISTRATION_EVENT.equals(event.eventAction()))
				.map(RdapEvent::eventDate)
				.findFirst();
	}

	private static String tldOf(String domain) {
		return domain.substring(domain.lastIndexOf('.') + 1);
	}

	private static String withTrailingSlash(String url) {
		return url.endsWith("/") ? url : url + "/";
	}

	record RdapBootstrap(List<List<List<String>>> services) {
	}

	record RdapDomain(List<RdapEvent> events) {
	}

	record RdapEvent(String eventAction, Instant eventDate) {
	}
}
