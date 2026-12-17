package com.geopolitical_dude.be_service.gdelt;

import java.util.HashSet;
import java.util.Optional;
import java.util.function.Consumer;

import org.springframework.stereotype.Component;

import com.geopolitical_dude.be_service.domain.GeoEvent;
import com.geopolitical_dude.be_service.domain.Region;
import com.geopolitical_dude.be_service.domain.SeverityPolicy;

/**
 * Normalizes and filters raw GDELT 2.0 export rows. Rows are dropped when malformed, duplicated, or located
 * outside every {@link Region}. Never throws on bad input.
 */
@Component
class GdeltEventNormalizer {

	/** Column count of a GDELT 2.0 events export row. */
	static final int COLUMN_COUNT = 61;

	private static final int GLOBAL_EVENT_ID = 0;
	private static final int SQL_DATE = 1;
	private static final int ACTOR1_NAME = 6;
	private static final int ACTOR2_NAME = 16;
	private static final int EVENT_CODE = 26;
	private static final int GOLDSTEIN_SCALE = 30;
	private static final int NUM_SOURCES = 32;
	private static final int AVG_TONE = 34;
	private static final int ACTOR1_GEO_COUNTRY = 37;
	private static final int ACTOR2_GEO_COUNTRY = 45;
	private static final int ACTION_GEO_FULL_NAME = 52;
	private static final int ACTION_GEO_COUNTRY = 53;
	private static final int ACTION_GEO_LAT = 56;
	private static final int ACTION_GEO_LONG = 57;
	private static final int SOURCE_URL = 60;

	private static final int MAX_TEXT = 255;
	private static final int MAX_URL = 2048;

	/** Returns a row handler for one file; it remembers ids so each event is emitted at most once. */
	Consumer<String[]> rowHandler(Consumer<GeoEvent> sink) {
		var seenIds = new HashSet<Long>();
		return columns -> normalize(columns)
				.filter(event -> seenIds.add(event.id()))
				.ifPresent(sink);
	}

	Optional<GeoEvent> normalize(String[] c) {
		if (c == null || c.length < COLUMN_COUNT) {
			return Optional.empty();
		}
		var id = GdeltFields.positiveLong(c[GLOBAL_EVENT_ID]);
		var date = GdeltFields.date(c[SQL_DATE]);
		var eventCode = GdeltFields.cameoCode(c[EVENT_CODE]);
		var country = GdeltFields.firstFips(c[ACTION_GEO_COUNTRY], c[ACTOR1_GEO_COUNTRY], c[ACTOR2_GEO_COUNTRY]);
		if (id.isEmpty() || date.isEmpty() || eventCode.isEmpty() || country.isEmpty()) {
			return Optional.empty();
		}
		var region = Region.fromFips(country.get());
		if (region.isEmpty()) {
			return Optional.empty();
		}

		Double goldstein = GdeltFields.decimal(c[GOLDSTEIN_SCALE], -10.0, 10.0);
		Integer numSources = GdeltFields.integer(c[NUM_SOURCES]);

		// Coordinates are only meaningful as a pair.
		Double lat = GdeltFields.decimal(c[ACTION_GEO_LAT], -90.0, 90.0);
		Double lon = GdeltFields.decimal(c[ACTION_GEO_LONG], -180.0, 180.0);
		if (lat == null || lon == null) {
			lat = null;
			lon = null;
		}

		String code = eventCode.get();
		return Optional.of(new GeoEvent(
				id.get(),
				date.get(),
				code,
				country.get(),
				region.get(),
				SeverityPolicy.classify(code.substring(0, 2), goldstein, numSources),
				GdeltFields.text(c[ACTOR1_NAME], MAX_TEXT),
				GdeltFields.text(c[ACTOR2_NAME], MAX_TEXT),
				goldstein,
				numSources,
				GdeltFields.decimal(c[AVG_TONE], -100.0, 100.0),
				lat,
				lon,
				GdeltFields.text(c[ACTION_GEO_FULL_NAME], MAX_TEXT),
				GdeltFields.text(c[SOURCE_URL], MAX_URL)));
	}
}
