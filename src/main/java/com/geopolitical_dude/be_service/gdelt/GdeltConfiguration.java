package com.geopolitical_dude.be_service.gdelt;

import java.net.http.HttpClient;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class GdeltConfiguration {

	@Bean
	HttpClient gdeltHttpClient(GdeltProperties properties) {
		// Redirect.NORMAL never follows an https -> http redirect.
		return HttpClient.newBuilder()
				.connectTimeout(properties.connectTimeout())
				.followRedirects(HttpClient.Redirect.NORMAL)
				.build();
	}
}
