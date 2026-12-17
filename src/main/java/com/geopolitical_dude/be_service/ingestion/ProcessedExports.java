package com.geopolitical_dude.be_service.ingestion;

/** Remembers which exports have been ingested. */
public interface ProcessedExports {

	boolean contains(String exportName);

	void add(String exportName);
}
