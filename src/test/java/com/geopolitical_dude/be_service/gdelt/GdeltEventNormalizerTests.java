package com.geopolitical_dude.be_service.gdelt;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.geopolitical_dude.be_service.domain.GeoEvent;
import com.geopolitical_dude.be_service.domain.Region;
import com.geopolitical_dude.be_service.domain.Severity;

class GdeltEventNormalizerTests {

	private final GdeltEventNormalizer normalizer = new GdeltEventNormalizer();

	private static String[] row(long id, String eventCode, String actionCountry, String sources, String goldstein) {
		String[] c = new String[GdeltEventNormalizer.COLUMN_COUNT];
		Arrays.fill(c, "");
		c[0] = Long.toString(id);
		c[1] = "20261216";
		c[6] = "REBELS";
		c[26] = eventCode;
		c[30] = goldstein;
		c[32] = sources;
		c[34] = "-3.5";
		c[52] = "Kyiv, Ukraine";
		c[53] = actionCountry;
		c[56] = "50.45";
		c[57] = "30.52";
		c[60] = "https://example.org/a";
		return c;
	}

	@Test
	void mapsValidRowToEvent() {
		assertThat(normalizer.normalize(row(1, "190", "UP", "2", "-10"))).hasValueSatisfying(e -> {
			assertThat(e.id()).isEqualTo(1);
			assertThat(e.region()).isEqualTo(Region.EEUR);
			assertThat(e.severity()).isEqualTo(Severity.HIGH);
			assertThat(e.eventCode()).isEqualTo("190");
			assertThat(e.latitude()).isEqualTo(50.45);
			assertThat(e.sourceUrl()).isEqualTo("https://example.org/a");
		});
	}

	@Test
	void rowHandlerEmitsEachIdOnce() {
		List<GeoEvent> out = new ArrayList<>();
		var handler = normalizer.rowHandler(out::add);

		handler.accept(row(5, "190", "UP", "2", "-5"));
		handler.accept(row(5, "190", "UP", "2", "-5"));
		handler.accept(row(6, "190", "UP", "2", "-5"));

		assertThat(out).extracting(GeoEvent::id).containsExactly(5L, 6L);
	}

	@Test
	void handlersDoNotShareDedupState() {
		List<GeoEvent> out = new ArrayList<>();

		normalizer.rowHandler(out::add).accept(row(5, "190", "UP", "2", "-5"));
		normalizer.rowHandler(out::add).accept(row(5, "190", "UP", "2", "-5"));

		assertThat(out).hasSize(2);
	}

	@Test
	void dropsMalformedAndOutOfScopeRows() {
		assertThat(normalizer.normalize(new String[] { "1", "2" })).isEmpty();
		assertThat(normalizer.normalize(null)).isEmpty();
		assertThat(normalizer.normalize(row(0, "190", "UP", "2", "0"))).isEmpty();
		assertThat(normalizer.normalize(row(7, "abc", "UP", "2", "0"))).isEmpty();
		assertThat(normalizer.normalize(row(8, "190", "UK", "2", "0"))).isEmpty(); // unmapped country
		assertThat(normalizer.normalize(row(9, "190", "", "2", "0"))).isEmpty();
	}

	@Test
	void toleratesBadNumbersAndCoordinates() {
		String[] c = row(10, "043", "EG", "x", "NaN");
		c[56] = "999";

		assertThat(normalizer.normalize(c)).hasValueSatisfying(e -> {
			assertThat(e.region()).isEqualTo(Region.MENA);
			assertThat(e.goldsteinScale()).isNull();
			assertThat(e.numSources()).isNull();
			assertThat(e.latitude()).isNull();
			assertThat(e.longitude()).isNull();
			assertThat(e.severity()).isEqualTo(Severity.LOW);
		});
	}

	@Test
	void fallsBackToActorCountryWhenActionCountryMissing() {
		String[] c = row(11, "145", "", "2", "-6.5");
		c[37] = "br";

		assertThat(normalizer.normalize(c)).hasValueSatisfying(e -> {
			assertThat(e.region()).isEqualTo(Region.CSA);
			assertThat(e.countryCode()).isEqualTo("BR");
		});
	}
}
