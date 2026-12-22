package com.bryangallardo.detector.ratelimit;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.github.benmanes.caffeine.cache.Ticker;

@Configuration
@EnableConfigurationProperties(RateLimitProperties.class)
class RateLimitConfig {

	// Solo se limita el API: el estado de salud y la documentación quedan libres.
	@Bean
	FilterRegistrationBean<RateLimitFilter> rateLimitFilter(RateLimitProperties properties) {
		var registration = new FilterRegistrationBean<>(new RateLimitFilter(properties, Ticker.systemTicker()));
		registration.addUrlPatterns("/api/*");
		return registration;
	}
}
