package com.bryangallardo.detector.analysis.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RdapRegistrationDateProviderTest {

	private static final String BOOTSTRAP_URL = "https://iana.test/rdap/dns.json";
	private static final String BOOTSTRAP = """
			{ "services": [
			    [ ["com", "net"], ["https://rdap.com.test/v1/"] ],
			    [ ["ec"], ["https://rdap.ec.test"] ]
			] }
			""";

	private MockRestServiceServer server;
	private RdapRegistrationDateProvider provider;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();

		var properties = new RdapProperties(URI.create(BOOTSTRAP_URL), Duration.ofSeconds(3), Duration.ofSeconds(5),
				Duration.ofHours(24), null);
		var clock = Clock.fixed(Instant.parse("2026-12-21T12:00:00Z"), ZoneOffset.UTC);

		provider = new RdapRegistrationDateProvider(builder.build(), properties, clock);
	}

	private static String domainResponse(String registrationDate) {
		return """
				{ "ldhName": "example.com", "events": [
				    { "eventAction": "expiration", "eventDate": "2030-01-01T00:00:00Z" },
				    { "eventAction": "registration", "eventDate": "%s" }
				] }
				""".formatted(registrationDate);
	}

	@Test
	@DisplayName("obtiene la fecha de registro del servidor RDAP del TLD")
	void findsRegistrationDate() {
		server.expect(requestTo(BOOTSTRAP_URL)).andRespond(withSuccess(BOOTSTRAP, MediaType.APPLICATION_JSON));
		server.expect(requestTo("https://rdap.com.test/v1/domain/banco-falso.com"))
				.andRespond(withSuccess(domainResponse("2026-12-11T08:30:00Z"), MediaType.APPLICATION_JSON));

		assertThat(provider.findRegistrationDate("banco-falso.com"))
				.contains(Instant.parse("2026-12-11T08:30:00Z"));
		server.verify();
	}

	@Test
	@DisplayName("agrega la barra final a los servidores que no la tienen")
	void appendsTrailingSlashToServerUrl() {
		server.expect(requestTo(BOOTSTRAP_URL)).andRespond(withSuccess(BOOTSTRAP, MediaType.APPLICATION_JSON));
		server.expect(requestTo("https://rdap.ec.test/domain/produbanco.com.ec"))
				.andRespond(withSuccess(domainResponse("2004-07-13T23:00:00Z"), MediaType.APPLICATION_JSON));

		assertThat(provider.findRegistrationDate("produbanco.com.ec")).isPresent();
		server.verify();
	}

	@Test
	@DisplayName("descarga el bootstrap una sola vez para varias consultas")
	void cachesBootstrap() {
		server.expect(once(), requestTo(BOOTSTRAP_URL))
				.andRespond(withSuccess(BOOTSTRAP, MediaType.APPLICATION_JSON));
		server.expect(requestTo("https://rdap.com.test/v1/domain/uno.com"))
				.andRespond(withSuccess(domainResponse("2020-01-01T00:00:00Z"), MediaType.APPLICATION_JSON));
		server.expect(requestTo("https://rdap.com.test/v1/domain/dos.net"))
				.andRespond(withSuccess(domainResponse("2021-01-01T00:00:00Z"), MediaType.APPLICATION_JSON));

		provider.findRegistrationDate("uno.com");
		provider.findRegistrationDate("dos.net");

		server.verify();
	}

	@Test
	@DisplayName("devuelve vacío si el TLD no tiene servidor RDAP")
	void returnsEmptyForUnknownTld() {
		server.expect(requestTo(BOOTSTRAP_URL)).andRespond(withSuccess(BOOTSTRAP, MediaType.APPLICATION_JSON));

		assertThat(provider.findRegistrationDate("sitio.desconocido")).isEmpty();
		server.verify();
	}

	@Test
	@DisplayName("devuelve vacío si el dominio no existe")
	void returnsEmptyWhenDomainNotFound() {
		server.expect(requestTo(BOOTSTRAP_URL)).andRespond(withSuccess(BOOTSTRAP, MediaType.APPLICATION_JSON));
		server.expect(requestTo("https://rdap.com.test/v1/domain/no-existe.com")).andRespond(withResourceNotFound());

		assertThat(provider.findRegistrationDate("no-existe.com")).isEmpty();
	}

	@Test
	@DisplayName("devuelve vacío si el servidor RDAP falla")
	void returnsEmptyWhenServerFails() {
		server.expect(requestTo(BOOTSTRAP_URL)).andRespond(withSuccess(BOOTSTRAP, MediaType.APPLICATION_JSON));
		server.expect(requestTo("https://rdap.com.test/v1/domain/banco.com")).andRespond(withServerError());

		assertThat(provider.findRegistrationDate("banco.com")).isEmpty();
	}

	@Test
	@DisplayName("devuelve vacío si no se puede descargar el bootstrap")
	void returnsEmptyWhenBootstrapFails() {
		server.expect(requestTo(BOOTSTRAP_URL)).andRespond(withServerError());

		assertThat(provider.findRegistrationDate("banco.com")).isEmpty();
	}

	@Test
	@DisplayName("devuelve vacío si la respuesta no tiene evento de registro")
	void returnsEmptyWithoutRegistrationEvent() {
		server.expect(requestTo(BOOTSTRAP_URL)).andRespond(withSuccess(BOOTSTRAP, MediaType.APPLICATION_JSON));
		server.expect(requestTo("https://rdap.com.test/v1/domain/raro.com"))
				.andRespond(withSuccess("{ \"events\": [] }", MediaType.APPLICATION_JSON));

		assertThat(provider.findRegistrationDate("raro.com")).isEmpty();
	}
}
