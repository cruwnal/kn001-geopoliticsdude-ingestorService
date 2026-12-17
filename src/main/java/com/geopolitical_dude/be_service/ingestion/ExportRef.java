package com.geopolitical_dude.be_service.ingestion;

import java.net.URI;

/** Identifies one published export file. {@code name} is unique and stable (e.g. a timestamped file name). */
public record ExportRef(String name, URI location) {
}
