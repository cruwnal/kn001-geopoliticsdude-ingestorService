package com.geopolitical_dude.be_service.gdelt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;

class ZipRowReaderTests {

	@Test
	void streamsTabDelimitedRowsKeepingEmptyFields() throws IOException {
		byte[] zip = zip("20261216170000.export.CSV", "a\tb\t\n\nc\td\te\n");
		List<String[]> rows = new ArrayList<>();

		ZipRowReader.read(new ByteArrayInputStream(zip), 1024, rows::add);

		assertThat(rows).hasSize(2);
		assertThat(rows.get(0)).containsExactly("a", "b", "");
		assertThat(rows.get(1)).containsExactly("c", "d", "e");
	}

	@Test
	void ignoresNonCsvEntries() throws IOException {
		byte[] zip = zip("readme.txt", "a\tb\n");
		List<String[]> rows = new ArrayList<>();

		ZipRowReader.read(new ByteArrayInputStream(zip), 1024, rows::add);

		assertThat(rows).isEmpty();
	}

	@Test
	void abortsWhenEntryExceedsLimit() throws IOException {
		byte[] zip = zip("x.export.CSV", "a\tb\n".repeat(1000));

		assertThatThrownBy(() -> ZipRowReader.read(new ByteArrayInputStream(zip), 100, _ -> { }))
				.isInstanceOf(IOException.class);
	}

	private static byte[] zip(String name, String content) throws IOException {
		var out = new ByteArrayOutputStream();
		try (var zos = new ZipOutputStream(out)) {
			zos.putNextEntry(new ZipEntry(name));
			zos.write(content.getBytes(StandardCharsets.UTF_8));
			zos.closeEntry();
		}
		return out.toByteArray();
	}
}
