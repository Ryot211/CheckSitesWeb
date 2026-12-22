package com.bryangallardo.detector.analysis.registration;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import com.github.benmanes.caffeine.cache.Ticker;

/**
 * Decorador que guarda en memoria las respuestas de otro proveedor. La fecha de
 * registro de un dominio no cambia, así que se guarda mucho tiempo; un "no se
 * sabe" (servidor caído, TLD sin RDAP) se guarda poco, por si fue momentáneo.
 */
public class CachingRegistrationDateProvider implements RegistrationDateProvider {

	private final RegistrationDateProvider delegate;
	private final Cache<String, Optional<Instant>> cache;

	public CachingRegistrationDateProvider(RegistrationDateProvider delegate, Duration foundTtl,
			Duration notFoundTtl, long maxSize, Ticker ticker) {
		this.delegate = delegate;
		this.cache = Caffeine.newBuilder()
				.maximumSize(maxSize)
				.expireAfter(Expiry.creating((String domain, Optional<Instant> date) ->
						date.isPresent() ? foundTtl : notFoundTtl))
				.ticker(ticker)
				.build();
	}

	@Override
	public Optional<Instant> findRegistrationDate(String domain) {
		return cache.get(domain, delegate::findRegistrationDate);
	}
}
