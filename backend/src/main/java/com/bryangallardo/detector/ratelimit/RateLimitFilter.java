package com.bryangallardo.detector.ratelimit;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;

import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.TimeMeter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Limita las consultas por cliente con el algoritmo de token bucket: cada cliente
 * tiene un "balde" con N fichas que se recargan a lo largo de un minuto, y cada
 * consulta gasta una.
 *
 * Para identificar al cliente se usa su IP, solo en memoria: se descarta tras un
 * tiempo sin actividad y nunca se escribe en los logs.
 */
public class RateLimitFilter extends OncePerRequestFilter {

	private static final String PROBLEM_BODY = """
			{"type":"about:blank","title":"Too Many Requests","status":429,\
			"detail":"Se superó el límite de consultas. Intenta de nuevo en %s."}""";

	private final RateLimitProperties properties;
	private final TimeMeter timeMeter;
	private final Cache<String, Bucket> bucketsByClient;

	public RateLimitFilter(RateLimitProperties properties, Ticker ticker) {
		this.properties = properties;
		// Los baldes y el caché miden el tiempo con el mismo reloj, así los tests
		// pueden adelantarlo sin esperar.
		this.timeMeter = new TimeMeter() {
			@Override
			public long currentTimeNanos() {
				return ticker.read();
			}

			@Override
			public boolean isWallClockBased() {
				return false;
			}
		};
		this.bucketsByClient = Caffeine.newBuilder()
				.expireAfterAccess(properties.clientExpiry())
				.ticker(ticker)
				.build();
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		Bucket bucket = bucketsByClient.get(request.getRemoteAddr(), client -> newBucket());
		ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

		if (probe.isConsumed()) {
			chain.doFilter(request, response);
			return;
		}

		// Se redondea hacia arriba: si faltan 19,9 segundos, reintentar a los 19 volvería a fallar.
		long retryAfterSeconds = Math.max(1, ceilToSeconds(probe.getNanosToWaitForRefill()));
		response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
		response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write(PROBLEM_BODY.formatted(describeSeconds(retryAfterSeconds)));
	}

	private static long ceilToSeconds(long nanos) {
		long nanosPerSecond = TimeUnit.SECONDS.toNanos(1);
		return (nanos + nanosPerSecond - 1) / nanosPerSecond;
	}

	private static String describeSeconds(long seconds) {
		return seconds == 1 ? "1 segundo" : seconds + " segundos";
	}

	private Bucket newBucket() {
		int requests = properties.requestsPerMinute();
		return Bucket.builder()
				.addLimit(limit -> limit.capacity(requests).refillGreedy(requests, Duration.ofMinutes(1)))
				.withCustomTimePrecision(timeMeter)
				.build();
	}
}
