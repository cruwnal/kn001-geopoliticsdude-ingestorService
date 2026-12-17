package com.geopolitical_dude.be_service.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RegionTests {

	@Test
	void mapsFipsCodesToRegions() {
		assertThat(Region.fromFips("UP")).contains(Region.EEUR);
		assertThat(Region.fromFips("EG")).contains(Region.MENA);
		assertThat(Region.fromFips("NI")).contains(Region.SSA);
		assertThat(Region.fromFips("CH")).contains(Region.INDO_PAC);
		assertThat(Region.fromFips("US")).contains(Region.AMER);
		assertThat(Region.fromFips("BR")).contains(Region.CSA);
	}

	@Test
	void unmappedOrInvalidCodesAreEmpty() {
		assertThat(Region.fromFips("UK")).isEmpty();
		assertThat(Region.fromFips("")).isEmpty();
		assertThat(Region.fromFips(null)).isEmpty();
	}

	@Test
	void persistedCodesMatchTheSchema() {
		assertThat(Region.values()).extracting(Region::code)
				.containsExactly("EEUR", "MENA", "SSA", "INDO-PAC", "AMER", "CSA");
	}
}
