package com.geopolitical_dude.be_service.gdelt;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;

import com.geopolitical_dude.be_service.ingestion.ExportRef;

/** Parses {@code lastupdate.txt}: lines of {@code <size> <md5> <url>}. */
final class LastUpdateParser {

	private static final String EXPORT_SUFFIX = ".export.csv.zip";

	private LastUpdateParser() {
	}

	/**
	 * Returns the export file listed in {@code body}. The host must match the feed host, and the scheme is
	 * forced to HTTPS even though GDELT lists plain-HTTP links.
	 */
	static Optional<ExportRef> parse(String body, URI feedUrl) {
		for (String line : body.split("\\R")) {
			String[] parts = line.trim().split("\\s+");
			if (parts.length != 3 || !parts[2].toLowerCase(Locale.ROOT).endsWith(EXPORT_SUFFIX)) {
				continue;
			}
			try {
				URI listed = new URI(parts[2]);
				if (listed.getHost() == null || !listed.getHost().equalsIgnoreCase(feedUrl.getHost())
						|| listed.getRawUserInfo() != null || listed.getRawQuery() != null) {
					continue;
				}
				String path = listed.getPath();
				String name = path.substring(path.lastIndexOf('/') + 1);
				return Optional.of(new ExportRef(name, new URI("https", feedUrl.getHost(), path, null)));
			}
			catch (URISyntaxException _) {
				// Malformed line: ignore it and keep looking.
			}
		}
		return Optional.empty();
	}
}
