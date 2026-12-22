package com.bryangallardo.detector.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RateLimitFilterTest {

	private static final int REQUESTS_PER_MINUTE = 3;

	private final AtomicLong nanos = new AtomicLong();
	private final RateLimitFilter filter = new RateLimitFilter(
			new RateLimitProperties(REQUESTS_PER_MINUTE, Duration.ofMinutes(10)), nanos::get);

	private MockHttpServletResponse requestFrom(String ip) throws Exception {
		var request = new MockHttpServletRequest("POST", "/api/v1/domains/analysis");
		request.setRemoteAddr(ip);
		var response = new MockHttpServletResponse();
		filter.doFilter(request, response, new MockFilterChain());
		return response;
	}

	@Test
	@DisplayName("deja pasar las consultas dentro del límite")
	void allowsRequestsWithinLimit() throws Exception {
		for (int i = 0; i < REQUESTS_PER_MINUTE; i++) {
			assertThat(requestFrom("203.0.113.10").getStatus()).isEqualTo(HttpStatus.OK.value());
		}
	}

	@Test
	@DisplayName("rechaza con 429 y Retry-After al superar el límite")
	void rejectsRequestsOverLimit() throws Exception {
		for (int i = 0; i < REQUESTS_PER_MINUTE; i++) {
			requestFrom("203.0.113.10");
		}

		var response = requestFrom("203.0.113.10");

		assertThat(response.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());
		assertThat(response.getContentType()).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		// Con 3 consultas por minuto, la próxima ficha llega en 20 segundos exactos.
		assertThat(response.getHeader(HttpHeaders.RETRY_AFTER)).isEqualTo("20");
		assertThat(response.getContentAsString()).contains("\"status\":429");
	}

	@Test
	@DisplayName("usa el singular cuando falta un solo segundo")
	void usesSingularForOneSecond() throws Exception {
		// Con 3 consultas por minuto, una ficha se recarga cada 20 segundos.
		for (int i = 0; i < REQUESTS_PER_MINUTE; i++) {
			requestFrom("203.0.113.10");
		}
		nanos.addAndGet(Duration.ofSeconds(19).toNanos());

		var response = requestFrom("203.0.113.10");

		assertThat(response.getHeader(HttpHeaders.RETRY_AFTER)).isEqualTo("1");
		assertThat(response.getContentAsString()).contains("en 1 segundo.");
	}

	@Test
	@DisplayName("cuenta el límite por separado para cada cliente")
	void limitsEachClientSeparately() throws Exception {
		for (int i = 0; i < REQUESTS_PER_MINUTE; i++) {
			requestFrom("203.0.113.10");
		}

		assertThat(requestFrom("203.0.113.10").getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());
		assertThat(requestFrom("198.51.100.20").getStatus()).isEqualTo(HttpStatus.OK.value());
	}
}
