package com.geopolitical_dude.be_service.ingestion;

import java.util.Optional;
import java.util.function.Consumer;

import com.geopolitical_dude.be_service.domain.GeoEvent;

/** Source of event exports. Implementations signal failures with {@link ExportFeedException}. */
public interface ExportFeed {

	Optional<ExportRef> latest();

	/** Streams the normalized, in-scope events of {@code export} to {@code sink}, each event id at most once. */
	void read(ExportRef export, Consumer<GeoEvent> sink);
}
