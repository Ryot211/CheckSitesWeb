package com.bryangallardo.detector.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.bryangallardo.detector.analysis.phishing.KnownPhishingDomains;
import com.bryangallardo.detector.analysis.registration.RegistrationDateProvider;
import com.bryangallardo.detector.shared.ApiExceptionHandler;
import com.bryangallardo.detector.shared.TimeConfig;

@WebMvcTest(DomainAnalysisController.class)
@Import({ DomainAnalysisService.class, ApiExceptionHandler.class, TimeConfig.class })
class DomainAnalysisControllerTest {

	private static final String ENDPOINT = "/api/v1/domains/analysis";

	@Autowired
	private MockMvcTester mvc;

	// Sin red en los tests del controlador: Mockito devuelve Optional.empty() y false por defecto.
	@MockitoBean
	private RegistrationDateProvider registrationDateProvider;

	@MockitoBean
	private KnownPhishingDomains knownPhishingDomains;

	@Test
	@DisplayName("devuelve el dominio normalizado y la lista de señales")
	void returnsNormalizedDomainAndSignals() {
		var response = mvc.post().uri(ENDPOINT)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{ "domain": "Banco-Ejemplo.COM" }
						""");

		assertThat(response).hasStatusOk();
		assertThat(response).bodyJson().extractingPath("$.domain").isEqualTo("banco-ejemplo.com");
		assertThat(response).bodyJson().extractingPath("$.signals").asArray().isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "sinpunto", "-malo.com", "malo-.com", "https://banco.com/login", "banco ejemplo.com" })
	@DisplayName("rechaza lo que no es un nombre de dominio")
	void rejectsInvalidDomains(String domain) {
		var response = mvc.post().uri(ENDPOINT)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{ \"domain\": \"" + domain + "\" }");

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(response).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
		assertThat(response).bodyJson().extractingPath("$.errors.domain").isNotNull();
	}

	@Test
	@DisplayName("permite que una extensión de Chrome llame al API (CORS)")
	void allowsBrowserExtensionOrigin() {
		var response = mvc.options().uri(ENDPOINT)
				.header(HttpHeaders.ORIGIN, "chrome-extension://abcdefghijklmnop")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST");

		assertThat(response).hasStatusOk();
		assertThat(response).headers().hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
				"chrome-extension://abcdefghijklmnop");
	}

	@Test
	@DisplayName("rechaza las llamadas desde otros sitios web (CORS)")
	void rejectsOtherWebsites() {
		var response = mvc.options().uri(ENDPOINT)
				.header(HttpHeaders.ORIGIN, "https://sitio-cualquiera.com")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST");

		assertThat(response).hasStatus(HttpStatus.FORBIDDEN);
	}

	@Test
	@DisplayName("rechaza una solicitud sin dominio")
	void rejectsMissingDomain() {
		var response = mvc.post().uri(ENDPOINT)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}");

		assertThat(response).hasStatus(HttpStatus.BAD_REQUEST);
	}
}
