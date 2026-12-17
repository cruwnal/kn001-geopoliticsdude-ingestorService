package com.geopolitical_dude.be_service.persistence;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.geopolitical_dude.be_service.domain.GeoEvent;
import com.geopolitical_dude.be_service.ingestion.EventStore;

@Repository
class JdbcEventStore implements EventStore {

	static final int BATCH_SIZE = 500;

	static final String UPSERT_SQL = """
			INSERT INTO geo_events (
			    id, event_date, event_code, country_code, region_code, severity, actor1_name, actor2_name,
			    goldstein_scale, num_sources, avg_tone, latitude, longitude, location_name, source_url)
			VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
			ON CONFLICT (id) DO UPDATE SET
			    event_date = EXCLUDED.event_date,
			    event_code = EXCLUDED.event_code,
			    country_code = EXCLUDED.country_code,
			    region_code = EXCLUDED.region_code,
			    severity = EXCLUDED.severity,
			    actor1_name = EXCLUDED.actor1_name,
			    actor2_name = EXCLUDED.actor2_name,
			    goldstein_scale = EXCLUDED.goldstein_scale,
			    num_sources = EXCLUDED.num_sources,
			    avg_tone = EXCLUDED.avg_tone,
			    latitude = EXCLUDED.latitude,
			    longitude = EXCLUDED.longitude,
			    location_name = EXCLUDED.location_name,
			    source_url = EXCLUDED.source_url
			""";

	private final JdbcTemplate jdbc;

	JdbcEventStore(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public void upsertAll(List<GeoEvent> events) {
		if (events.isEmpty()) {
			return;
		}
		jdbc.batchUpdate(UPSERT_SQL, events, BATCH_SIZE, JdbcEventStore::bind);
	}

	private static void bind(PreparedStatement ps, GeoEvent e) throws SQLException {
		ps.setLong(1, e.id());
		ps.setDate(2, Date.valueOf(e.eventDate()));
		ps.setString(3, e.eventCode());
		ps.setString(4, e.countryCode());
		ps.setString(5, e.region().code());
		ps.setString(6, e.severity().name());
		ps.setString(7, e.actor1Name());
		ps.setString(8, e.actor2Name());
		ps.setObject(9, e.goldsteinScale(), Types.DOUBLE);
		ps.setObject(10, e.numSources(), Types.INTEGER);
		ps.setObject(11, e.avgTone(), Types.DOUBLE);
		ps.setObject(12, e.latitude(), Types.DOUBLE);
		ps.setObject(13, e.longitude(), Types.DOUBLE);
		ps.setString(14, e.locationName());
		ps.setString(15, e.sourceUrl());
	}
}
