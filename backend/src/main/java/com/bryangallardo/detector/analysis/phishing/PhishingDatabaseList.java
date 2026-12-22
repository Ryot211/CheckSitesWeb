package com.bryangallardo.detector.analysis.phishing;

import java.net.URI;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Dominios de phishing activos publicados por Phishing.Database (licencia MIT).
 * La lista se descarga completa y se consulta en memoria, así ningún dominio
 * analizado sale del servidor hacia terceros.
 */
@Component
public class PhishingDatabaseList implements KnownPhishingDomains {

	private static final Logger log = LoggerFactory.getLogger(PhishingDatabaseList.class);

	private final RestClient restClient;
	private final PhishingListProperties properties;

	// Se reemplaza el conjunto completo en cada actualización, sin modificarlo,
	// así las consultas concurrentes nunca ven una lista a medio cargar.
	private volatile Set<String> domains = Set.of();

	public PhishingDatabaseList(@Qualifier("phishingListRestClient") RestClient restClient,
			PhishingListProperties properties) {
		this.restClient = restClient;
		this.properties = properties;
	}

	@Override
	public boolean isKnownPhishing(String domain) {
		return domains.contains(domain.toLowerCase(Locale.ROOT));
	}

	/**
	 * Descarga las listas al arrancar y luego periódicamente. Si alguna descarga
	 * falla, se conserva la lista anterior en lugar de quedar vacía.
	 */
	@Scheduled(initialDelay = 0, fixedDelayString = "${detector.phishing-lists.refresh-interval}")
	public void refresh() {
		Set<String> downloaded = new HashSet<>();

		for (URI url : properties.urls()) {
			try {
				String body = restClient.get().uri(url).retrieve().body(String.class);
				downloaded.addAll(parseDomains(body));
			}
			catch (RestClientException exception) {
				log.warn("No se pudo descargar la lista de phishing {}: {}", url, exception.getMessage());
				return;
			}
		}

		domains = Set.copyOf(downloaded);
		log.info("Lista de phishing actualizada: {} dominios", domains.size());
	}

	static Set<String> parseDomains(String body) {
		Set<String> parsed = new HashSet<>();
		if (body == null) {
			return parsed;
		}

		for (String line : body.split("\\R")) {
			String domain = line.trim().toLowerCase(Locale.ROOT);
			if (!domain.isEmpty() && !domain.startsWith("#")) {
				parsed.add(domain);
			}
		}
		return parsed;
	}
}
