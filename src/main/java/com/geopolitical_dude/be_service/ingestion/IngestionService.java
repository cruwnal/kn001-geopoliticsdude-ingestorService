package com.geopolitical_dude.be_service.ingestion;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.geopolitical_dude.be_service.domain.GeoEvent;

/** Use case: ingest the newest export unless it was already processed. */
@Service
public class IngestionService {

	private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

	private final ExportFeed feed;
	private final EventStore store;
	private final ProcessedExports processed;

	public IngestionService(ExportFeed feed, EventStore store, ProcessedExports processed) {
		this.feed = feed;
		this.store = store;
		this.processed = processed;
	}

	/** Atomic: the events and the processed marker are committed together, or neither is. */
	@Transactional
	public void ingestLatest() {
		var latest = feed.latest();
		if (latest.isEmpty()) {
			log.warn("Feed lists no export");
			return;
		}
		ExportRef export = latest.get();
		if (processed.contains(export.name())) {
			log.debug("Skipping already processed export {}", export.name());
			return;
		}

		List<GeoEvent> events = new ArrayList<>();
		feed.read(export, events::add);

		store.upsertAll(events);
		processed.add(export.name());
		log.atInfo()
				.addKeyValue("export", export.name())
				.addKeyValue("events", events.size())
				.log("Ingested export");
	}
}
