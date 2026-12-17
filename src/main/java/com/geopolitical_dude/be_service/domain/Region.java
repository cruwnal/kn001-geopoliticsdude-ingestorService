package com.geopolitical_dude.be_service.domain;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Analyst regions and the FIPS 10-4 country codes (as used by GDELT) that belong to each.
 * Countries not listed (e.g. Western Europe) are out of scope.
 */
public enum Region {

	// Eastern Europe, Balkans, Baltics, Caucasus and Central Asia
	EEUR("EEUR", "RS UP BO MD PL EZ LO HU RO BU RI HR BK SI MJ KV MK AL LH LG EN GG AM AJ KZ UZ TX KG TI"),

	// Middle East and North Africa (includes Turkey, Sudan, Djibouti)
	MENA("MENA", "AG BA EG IR IZ IS JO KU LE LY MO MU QA SA SY TS TU AE YM WE GZ WI SU DJ"),

	// Sub-Saharan Africa
	SSA("SSA", "AO BN BC UV BY CM CV CT CD CN CF CG IV EK ER WZ ET GB GA GH GV PU KE LT LI MA MI ML MR MP MZ WA NG NI "
			+ "RW TP SG SE SL SO SF OD TZ TO UG ZA ZI"),

	// East, South and Southeast Asia plus Oceania
	INDO_PAC("INDO-PAC", "CH JA KS KN TW MG HK MC IN PK BG CE NP BT MV AF BM TH VM LA CB MY SN ID RP BX TT AS NZ PP FJ "
			+ "BP NH WS TN KR PS FM RM NR TV"),

	// North America
	AMER("AMER", "US CA MX"),

	// Central America, South America and the Caribbean
	CSA("CSA", "BH CS ES GT HO NU PM CO VE GY NS BR EC PE BL PA CI AR UY CU HA DR JM BF BB TD RQ");

	private static final Map<String, Region> BY_FIPS = Stream.of(values())
			.flatMap(region -> Arrays.stream(region.fipsCodes).map(fips -> Map.entry(fips, region)))
			// toUnmodifiableMap throws on duplicate keys, so a code listed under two regions fails fast.
			.collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));

	private final String code;
	private final String[] fipsCodes;

	Region(String code, String fipsCodes) {
		this.code = code;
		this.fipsCodes = fipsCodes.split(" ");
	}

	/** Value persisted as {@code region_code}. */
	public String code() {
		return code;
	}

	public static Optional<Region> fromFips(String fips) {
		return fips == null ? Optional.empty() : Optional.ofNullable(BY_FIPS.get(fips));
	}
}
