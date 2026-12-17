package com.geopolitical_dude.be_service.gdelt;

import java.io.BufferedReader;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.zip.ZipInputStream;

/** Streams tab-delimited rows out of a zip archive without buffering the archive. */
final class ZipRowReader {

	private ZipRowReader() {
	}

	/**
	 * @param maxEntryBytes uncompressed size limit per entry (zip-bomb guard)
	 * @throws IOException on read failure or when an entry exceeds {@code maxEntryBytes}
	 */
	static void read(InputStream zipBytes, long maxEntryBytes, Consumer<String[]> rows) throws IOException {
		try (var zip = new ZipInputStream(zipBytes, StandardCharsets.UTF_8)) {
			for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
				if (entry.isDirectory() || !entry.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
					continue;
				}
				var reader = new BufferedReader(
						new InputStreamReader(new LimitedInputStream(zip, maxEntryBytes), StandardCharsets.UTF_8));
				for (String line = reader.readLine(); line != null; line = reader.readLine()) {
					if (!line.isEmpty()) {
						rows.accept(line.split("\t", -1));
					}
				}
			}
		}
	}

	/** Fails once more than {@code limit} bytes have been read. */
	private static final class LimitedInputStream extends FilterInputStream {

		private long remaining;

		LimitedInputStream(InputStream in, long limit) {
			super(in);
			this.remaining = limit;
		}

		@Override
		public int read() throws IOException {
			int b = super.read();
			if (b >= 0) {
				consume(1);
			}
			return b;
		}

		@Override
		public int read(byte[] buf, int off, int len) throws IOException {
			int n = super.read(buf, off, len);
			if (n > 0) {
				consume(n);
			}
			return n;
		}

		private void consume(int n) throws IOException {
			remaining -= n;
			if (remaining < 0) {
				throw new IOException("Uncompressed entry exceeds size limit");
			}
		}

		@Override
		public void close() {
			// The enclosing ZipInputStream owns the underlying stream.
		}
	}
}
