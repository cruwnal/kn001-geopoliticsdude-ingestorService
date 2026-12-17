package com.geopolitical_dude.be_service.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.geopolitical_dude.be_service.ingestion.ProcessedExports;

@Repository
class JdbcProcessedExports implements ProcessedExports {

	private final JdbcTemplate jdbc;

	JdbcProcessedExports(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public boolean contains(String exportName) {
		return Boolean.TRUE.equals(jdbc.queryForObject(
				"SELECT EXISTS (SELECT 1 FROM processed_exports WHERE name = ?)", Boolean.class, exportName));
	}

	@Override
	public void add(String exportName) {
		jdbc.update("INSERT INTO processed_exports (name) VALUES (?) ON CONFLICT (name) DO NOTHING", exportName);
	}
}
