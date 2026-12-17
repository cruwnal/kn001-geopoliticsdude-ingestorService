package com.geopolitical_dude.be_service.ingestion;

import java.util.List;

import com.geopolitical_dude.be_service.domain.GeoEvent;

public interface EventStore {

	/** Inserts new events and overwrites existing ones with the same id. Ids in {@code events} are unique. */
	void upsertAll(List<GeoEvent> events);
}
