package com.geopolitical_dude.be_service.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SeverityPolicyTests {

	@Test
	void massViolenceIsCritical() {
		assertThat(SeverityPolicy.classify("20", 0.0, 1)).isEqualTo(Severity.CRITICAL);
	}

	@Test
	void useOfForceDependsOnSourceCount() {
		assertThat(SeverityPolicy.classify("19", -10.0, 5)).isEqualTo(Severity.CRITICAL);
		assertThat(SeverityPolicy.classify("19", -10.0, 4)).isEqualTo(Severity.HIGH);
		assertThat(SeverityPolicy.classify("19", -10.0, null)).isEqualTo(Severity.HIGH);
	}

	@Test
	void assaultIsHigh() {
		assertThat(SeverityPolicy.classify("18", -9.0, null)).isEqualTo(Severity.HIGH);
	}

	@Test
	void confrontationRootsAreElevated() {
		assertThat(SeverityPolicy.classify("14", -2.0, 1)).isEqualTo(Severity.ELEVATED);
	}

	@Test
	void otherRootsUseGoldsteinThreshold() {
		assertThat(SeverityPolicy.classify("03", -5.0, 1)).isEqualTo(Severity.ELEVATED);
		assertThat(SeverityPolicy.classify("03", 4.0, 1)).isEqualTo(Severity.LOW);
		assertThat(SeverityPolicy.classify("03", null, 1)).isEqualTo(Severity.LOW);
	}
}
