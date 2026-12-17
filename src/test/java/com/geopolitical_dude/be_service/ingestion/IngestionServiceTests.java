package com.geopolitical_dude.be_service.ingestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import com.geopolitical_dude.be_service.domain.GeoEvent;
import com.geopolitical_dude.be_service.domain.Region;
import com.geopolitical_dude.be_service.domain.Severity;

class IngestionServiceTests {

	private static final ExportRef EXPORT = new ExportRef("a.export.CSV.zip", URI.create("https://x/a.export.CSV.zip"));

	private final FakeFeed feed = new FakeFeed();
	private final FakeStore store = new FakeStore();
	private final FakeProcessed processed = new FakeProcessed();
	private final IngestionService service = new IngestionService(feed, store, processed);

	@Test
	void storesEventsAndMarksExportProcessed() {
		feed.latest = Optional.of(EXPORT);
		feed.events = List.of(event(1), event(2));

		service.ingestLatest();

		assertThat(store.stored).extracting(GeoEvent::id).containsExactly(1L, 2L);
		assertThat(processed.names).containsExactly(EXPORT.name());
	}

	@Test
	void skipsAlreadyProcessedExport() {
		feed.latest = Optional.of(EXPORT);
		feed.events = List.of(event(1));
		processed.names.add(EXPORT.name());

		service.ingestLatest();

		assertThat(feed.readCalls).isZero();
		assertThat(store.stored).isEmpty();
	}

	@Test
	void doesNothingWhenFeedListsNoExport() {
		feed.latest = Optional.empty();

		service.ingestLatest();

		assertThat(store.stored).isEmpty();
		assertThat(processed.names).isEmpty();
	}

	@Test
	void doesNotMarkProcessedWhenStoreFails() {
		feed.latest = Optional.of(EXPORT);
		feed.events = List.of(event(1));
		store.fail = true;

		assertThatThrownBy(service::ingestLatest).isInstanceOf(IllegalStateException.class);

		assertThat(processed.names).isEmpty();
	}

	private static GeoEvent event(long id) {
		return new GeoEvent(id, LocalDate.of(2026, 12, 16), "190", "UP", Region.EEUR, Severity.HIGH,
				null, null, null, null, null, null, null, null, null);
	}

	private static final class FakeFeed implements ExportFeed {

		Optional<ExportRef> latest = Optional.empty();
		List<GeoEvent> events = List.of();
		int readCalls;

		@Override
		public Optional<ExportRef> latest() {
			return latest;
		}

		@Override
		public void read(ExportRef export, Consumer<GeoEvent> sink) {
			readCalls++;
			events.forEach(sink);
		}
	}

	private static final class FakeStore implements EventStore {

		final List<GeoEvent> stored = new ArrayList<>();
		boolean fail;

		@Override
		public void upsertAll(List<GeoEvent> events) {
			if (fail) {
				throw new IllegalStateException("db down");
			}
			stored.addAll(events);
		}
	}

	private static final class FakeProcessed implements ProcessedExports {

		final Set<String> names = new HashSet<>();

		@Override
		public boolean contains(String exportName) {
			return names.contains(exportName);
		}

		@Override
		public void add(String exportName) {
			names.add(exportName);
		}
	}
}
