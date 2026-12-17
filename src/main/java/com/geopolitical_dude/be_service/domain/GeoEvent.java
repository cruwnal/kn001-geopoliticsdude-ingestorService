package com.geopolitical_dude.be_service.domain;

import java.time.LocalDate;

/** A normalized event. Actor, metric, coordinate, location and URL components may be {@code null}. */
public record GeoEvent(
		long id,
		LocalDate eventDate,
		String eventCode,
		String countryCode,
		Region region,
		Severity severity,
		String actor1Name,
		String actor2Name,
		Double goldsteinScale,
		Integer numSources,
		Double avgTone,
		Double latitude,
		Double longitude,
		String locationName,
		String sourceUrl) {
}
