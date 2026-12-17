package com.geopolitical_dude.be_service.gdelt;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;

import org.junit.jupiter.api.Test;

import com.geopolitical_dude.be_service.ingestion.ExportRef;

class LastUpdateParserTests {

	private static final URI FEED = URI.create("https://data.gdeltproject.org/gdeltv2/lastupdate.txt");

	@Test
	void picksExportAndUpgradesToHttps() {
		String body = """
				98885 aaa http://data.gdeltproject.org/gdeltv2/20261216170000.export.CSV.zip
				151994 bbb http://data.gdeltproject.org/gdeltv2/20261216170000.mentions.CSV.zip
				""";

		assertThat(LastUpdateParser.parse(body, FEED)).contains(new ExportRef("20261216170000.export.CSV.zip",
				URI.create("https://data.gdeltproject.org/gdeltv2/20261216170000.export.CSV.zip")));
	}

	@Test
	void rejectsForeignHostsAndGarbage() {
		String body = "1 aaa http://evil.example.com/x.export.CSV.zip\nnot a valid line\n";

		assertThat(LastUpdateParser.parse(body, FEED)).isEmpty();
	}
}
