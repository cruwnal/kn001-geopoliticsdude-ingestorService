package com.geopolitical_dude.be_service.gdelt;

import java.net.URI;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Settings under {@code geointel.gdelt.*}. The poll interval is resolved directly by the scheduler. */
@ConfigurationProperties("geointel.gdelt")
record GdeltProperties(
		@DefaultValue("https://data.gdeltproject.org/gdeltv2/lastupdate.txt") URI lastUpdateUrl,
		@DefaultValue("10s") Duration connectTimeout,
		@DefaultValue("120s") Duration requestTimeout,
		@DefaultValue("536870912") long maxUncompressedBytes) {
}
