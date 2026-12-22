package com.bryangallardo.detector.analysis.registration;

import java.net.http.HttpClient;
import java.time.Clock;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import com.github.benmanes.caffeine.cache.Ticker;

@Configuration
@EnableConfigurationProperties(RdapProperties.class)
class RdapClientConfig {

	@Bean
	RestClient rdapRestClient(RdapProperties properties) {
		HttpClient httpClient = HttpClient.newBuilder()
				.connectTimeout(properties.connectTimeout())
				.followRedirects(HttpClient.Redirect.NORMAL)
				.build();

		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(properties.readTimeout());

		return RestClient.builder()
				.requestFactory(requestFactory)
				.defaultHeader(HttpHeaders.ACCEPT, "application/rdap+json, application/json")
				.build();
	}

	// El servicio recibe el proveedor de RDAP envuelto en el caché, sin saber que
	// el caché existe: los dos cumplen la misma interfaz.
	@Bean
	RegistrationDateProvider registrationDateProvider(@Qualifier("rdapRestClient") RestClient rdapRestClient,
			RdapProperties properties, Clock clock) {
		var rdap = new RdapRegistrationDateProvider(rdapRestClient, properties, clock);
		var cache = properties.cache();

		return new CachingRegistrationDateProvider(rdap, cache.foundTtl(), cache.notFoundTtl(), cache.maxSize(),
				Ticker.systemTicker());
	}
}
