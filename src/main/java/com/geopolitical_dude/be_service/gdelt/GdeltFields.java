package com.geopolitical_dude.be_service.gdelt;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Null-safe, exception-free parsing of raw GDELT column values. Invalid input yields empty/null. */
final class GdeltFields {

	private static final Pattern FIPS = Pattern.compile("[A-Z]{2}");
	private static final DateTimeFormatter SQL_DATE =
			DateTimeFormatter.ofPattern("uuuuMMdd").withResolverStyle(ResolverStyle.STRICT);

	private GdeltFields() {
	}

	/** Trimmed text truncated to {@code maxLength}; {@code null} when blank. */
	static String text(String raw, int maxLength) {
		if (raw == null || raw.isBlank()) {
			return null;
		}
		String trimmed = raw.strip();
		return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
	}

	static Optional<Long> positiveLong(String raw) {
		try {
			long value = Long.parseLong(raw.strip());
			return value > 0 ? Optional.of(value) : Optional.empty();
		}
		catch (NumberFormatException | NullPointerException _) {
			return Optional.empty();
		}
	}

	static Integer integer(String raw) {
		try {
			return Integer.valueOf(raw.strip());
		}
		catch (NumberFormatException | NullPointerException _) {
			return null;
		}
	}

	/** Finite value within {@code [min, max]}, otherwise {@code null}. */
	static Double decimal(String raw, double min, double max) {
		try {
			double value = Double.parseDouble(raw.strip());
			return Double.isFinite(value) && value >= min && value <= max ? value : null;
		}
		catch (NumberFormatException | NullPointerException _) {
			return null;
		}
	}

	static Optional<LocalDate> date(String raw) {
		try {
			return Optional.of(LocalDate.parse(raw.strip(), SQL_DATE));
		}
		catch (DateTimeParseException | NullPointerException _) {
			return Optional.empty();
		}
	}

	/**
	 * Keeps digits only and restores a lost leading zero ({@code 43} becomes {@code 043}).
	 * Valid CAMEO event codes have 3 or 4 digits and a root code of 01-20.
	 */
	static Optional<String> cameoCode(String raw) {
		if (raw == null) {
			return Optional.empty();
		}
		String digits = raw.replaceAll("\\D", "");
		if (digits.length() == 2) {
			digits = "0" + digits;
		}
		if (digits.length() < 3 || digits.length() > 4) {
			return Optional.empty();
		}
		int root = Integer.parseInt(digits.substring(0, 2));
		return root >= 1 && root <= 20 ? Optional.of(digits) : Optional.empty();
	}

	/** First candidate that is a well-formed two-letter FIPS 10-4 code, upper-cased. */
	static Optional<String> firstFips(String... candidates) {
		for (String candidate : candidates) {
			if (candidate != null) {
				String fips = candidate.strip().toUpperCase(Locale.ROOT);
				if (FIPS.matcher(fips).matches()) {
					return Optional.of(fips);
				}
			}
		}
		return Optional.empty();
	}
}
