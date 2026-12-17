package com.geopolitical_dude.be_service.gdelt;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GdeltFieldsTests {

	@Test
	void cameoCodesAreNormalized() {
		assertThat(GdeltFields.cameoCode("43")).contains("043");
		assertThat(GdeltFields.cameoCode(" 0233 ")).contains("0233");
		assertThat(GdeltFields.cameoCode("1")).isEmpty();
		assertThat(GdeltFields.cameoCode("12345")).isEmpty();
		assertThat(GdeltFields.cameoCode("990")).isEmpty(); // root 99 does not exist
		assertThat(GdeltFields.cameoCode(null)).isEmpty();
	}

	@Test
	void fipsCodesAreUpperCasedAndValidated() {
		assertThat(GdeltFields.firstFips(null, "", " br ")).contains("BR");
		assertThat(GdeltFields.firstFips("USA", "1A")).isEmpty();
	}

	@Test
	void numbersNeverThrow() {
		assertThat(GdeltFields.positiveLong("12")).contains(12L);
		assertThat(GdeltFields.positiveLong("-1")).isEmpty();
		assertThat(GdeltFields.positiveLong(null)).isEmpty();
		assertThat(GdeltFields.integer("x")).isNull();
		assertThat(GdeltFields.decimal("Infinity", -10, 10)).isNull();
		assertThat(GdeltFields.decimal("11", -10, 10)).isNull();
		assertThat(GdeltFields.decimal(" 2.5 ", -10, 10)).isEqualTo(2.5);
	}

	@Test
	void datesAreStrict() {
		assertThat(GdeltFields.date("20261216")).isPresent();
		assertThat(GdeltFields.date("20261316")).isEmpty();
		assertThat(GdeltFields.date(null)).isEmpty();
	}

	@Test
	void textIsTrimmedTruncatedAndNullWhenBlank() {
		assertThat(GdeltFields.text("  abcdef ", 3)).isEqualTo("abc");
		assertThat(GdeltFields.text("   ", 3)).isNull();
		assertThat(GdeltFields.text(null, 3)).isNull();
	}
}
