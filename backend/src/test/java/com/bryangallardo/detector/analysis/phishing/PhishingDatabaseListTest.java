package com.bryangallardo.detector.analysis.phishing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class PhishingDatabaseListTest {

	private static final String FIRST_LIST = "https://lists.test/phishing-1.txt";
	private static final String SECOND_LIST = "https://lists.test/phishing-2.txt";

	private MockRestServiceServer server;
	private PhishingDatabaseList list;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();

		var properties = new PhishingListProperties(List.of(URI.create(FIRST_LIST), URI.create(SECOND_LIST)),
				Duration.ofSeconds(5), Duration.ofSeconds(60));
		list = new PhishingDatabaseList(builder.build(), properties);
	}

	@Test
	@DisplayName("interpreta un dominio por línea, sin comentarios ni líneas vacías")
	void parsesOneDomainPerLine() {
		var domains = PhishingDatabaseList.parseDomains("""
				# comentario
				banco-falso.com

				  PAGO-SEGURO.top \r
				""");

		assertThat(domains).containsExactlyInAnyOrder("banco-falso.com", "pago-seguro.top");
	}

	@Test
	@DisplayName("reconoce los dominios de todas las listas descargadas")
	void recognizesDomainsFromAllLists() {
		server.expect(requestTo(FIRST_LIST)).andRespond(withSuccess("banco-falso.com\n", MediaType.TEXT_PLAIN));
		server.expect(requestTo(SECOND_LIST)).andRespond(withSuccess("pago-seguro.top\n", MediaType.TEXT_PLAIN));

		list.refresh();

		assertThat(list.isKnownPhishing("banco-falso.com")).isTrue();
		assertThat(list.isKnownPhishing("PAGO-SEGURO.top")).isTrue();
		assertThat(list.isKnownPhishing("banco.com")).isFalse();
	}

	@Test
	@DisplayName("no marca nada antes de la primera descarga")
	void recognizesNothingBeforeFirstDownload() {
		assertThat(list.isKnownPhishing("banco-falso.com")).isFalse();
	}

	@Test
	@DisplayName("no marca el dominio padre de un subdominio listado")
	void doesNotFlagParentDomains() {
		server.expect(requestTo(FIRST_LIST))
				.andRespond(withSuccess("banco-falso.hosting-gratis.com\n", MediaType.TEXT_PLAIN));
		server.expect(requestTo(SECOND_LIST)).andRespond(withSuccess("", MediaType.TEXT_PLAIN));

		list.refresh();

		assertThat(list.isKnownPhishing("hosting-gratis.com")).isFalse();
	}

	@Test
	@DisplayName("conserva la lista anterior si una actualización falla")
	void keepsPreviousListWhenRefreshFails() {
		server.expect(requestTo(FIRST_LIST)).andRespond(withSuccess("banco-falso.com\n", MediaType.TEXT_PLAIN));
		server.expect(requestTo(SECOND_LIST)).andRespond(withSuccess("", MediaType.TEXT_PLAIN));
		list.refresh();

		server.reset();
		server.expect(requestTo(FIRST_LIST)).andRespond(withServerError());
		list.refresh();

		assertThat(list.isKnownPhishing("banco-falso.com")).isTrue();
	}
}
