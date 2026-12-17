package com.geopolitical_dude.be_service.gdelt;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.function.Consumer;

import org.springframework.stereotype.Component;

import com.geopolitical_dude.be_service.domain.GeoEvent;
import com.geopolitical_dude.be_service.ingestion.ExportFeed;
import com.geopolitical_dude.be_service.ingestion.ExportFeedException;
import com.geopolitical_dude.be_service.ingestion.ExportRef;

/** {@link ExportFeed} backed by the GDELT 2.0 HTTP endpoints. */
@Component
class GdeltExportFeed implements ExportFeed {

	private final HttpClient http;
	private final GdeltProperties properties;
	private final GdeltEventNormalizer normalizer;

	GdeltExportFeed(HttpClient http, GdeltProperties properties, GdeltEventNormalizer normalizer) {
		this.http = http;
		this.properties = properties;
		this.normalizer = normalizer;
	}

	@Override
	public Optional<ExportRef> latest() {
		try {
			var response = http.send(request(properties.lastUpdateUrl()),
					HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
			requireOk(response.statusCode());
			return LastUpdateParser.parse(response.body(), properties.lastUpdateUrl());
		}
		catch (IOException ex) {
			throw new ExportFeedException("Could not read lastupdate listing", ex);
		}
		catch (InterruptedException ex) {
			throw interrupted(ex);
		}
	}

	@Override
	public void read(ExportRef export, Consumer<GeoEvent> sink) {
		try {
			var response = http.send(request(export.location()), HttpResponse.BodyHandlers.ofInputStream());
			try (InputStream body = response.body()) {
				requireOk(response.statusCode());
				ZipRowReader.read(body, properties.maxUncompressedBytes(), normalizer.rowHandler(sink));
			}
		}
		catch (IOException ex) {
			throw new ExportFeedException("Could not read export " + export.name(), ex);
		}
		catch (InterruptedException ex) {
			throw interrupted(ex);
		}
	}

	private HttpRequest request(URI uri) {
		return HttpRequest.newBuilder(uri).timeout(properties.requestTimeout()).GET().build();
	}

	private static void requireOk(int status) {
		if (status != 200) {
			throw new ExportFeedException("GDELT responded with HTTP " + status);
		}
	}

	private static ExportFeedException interrupted(InterruptedException ex) {
		Thread.currentThread().interrupt();
		return new ExportFeedException("Interrupted while reading GDELT", ex);
	}
}
