package com.geopolitical_dude.be_service.gdelt;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Import;

class GdeltPropertiesTests {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withUserConfiguration(Config.class);

	@Test
	void defaultsApplyWhenNothingIsConfigured() {
		runner.run(context -> {
			var props = context.getBean(GdeltProperties.class);
			assertThat(props.lastUpdateUrl()).isEqualTo(URI.create("https://data.gdeltproject.org/gdeltv2/lastupdate.txt"));
			assertThat(props.requestTimeout()).isEqualTo(Duration.ofSeconds(120));
			assertThat(props.maxUncompressedBytes()).isEqualTo(536_870_912L);
		});
	}

	@Test
	void overridesAreBound() {
		runner.withPropertyValues("geointel.gdelt.request-timeout=5s").run(context ->
				assertThat(context.getBean(GdeltProperties.class).requestTimeout()).isEqualTo(Duration.ofSeconds(5)));
	}

	@EnableConfigurationProperties(GdeltProperties.class)
	@Import(GdeltConfiguration.class)
	static class Config {
	}
}
