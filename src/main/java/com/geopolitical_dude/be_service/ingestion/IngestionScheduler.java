package com.geopolitical_dude.be_service.ingestion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Triggers ingestion periodically. A failed run commits nothing and is retried on the next tick. */
@Component
class IngestionScheduler {

	private static final Logger log = LoggerFactory.getLogger(IngestionScheduler.class);

	private final IngestionService ingestionService;

	IngestionScheduler(IngestionService ingestionService) {
		this.ingestionService = ingestionService;
	}

	@Scheduled(fixedDelayString = "${geointel.poll-interval-ms:900000}")
	void poll() {
		try {
			ingestionService.ingestLatest();
		}
		catch (RuntimeException ex) {
			log.error("Ingestion run failed", ex);
		}
	}
}
