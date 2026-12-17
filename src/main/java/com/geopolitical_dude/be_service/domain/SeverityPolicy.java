package com.geopolitical_dude.be_service.domain;

/**
 * Severity rules, kept separate from parsing so they can change independently.
 * <ul>
 * <li>CRITICAL: mass violence (CAMEO root 20), or use of force (19) reported by 5+ sources</li>
 * <li>HIGH: use of force (19) or assault (18)</li>
 * <li>ELEVATED: threaten, protest, posture, reduce relations, coerce (13-17), or Goldstein &lt;= -5</li>
 * <li>LOW: everything else</li>
 * </ul>
 */
public final class SeverityPolicy {

	static final int CRITICAL_MIN_SOURCES = 5;
	static final double ELEVATED_MAX_GOLDSTEIN = -5.0;

	private SeverityPolicy() {
	}

	/**
	 * @param rootCode two-digit CAMEO root code
	 * @param goldsteinScale may be {@code null}
	 * @param numSources may be {@code null}
	 */
	public static Severity classify(String rootCode, Double goldsteinScale, Integer numSources) {
		return switch (rootCode) {
			case "20" -> Severity.CRITICAL;
			case "19" -> numSources != null && numSources >= CRITICAL_MIN_SOURCES ? Severity.CRITICAL : Severity.HIGH;
			case "18" -> Severity.HIGH;
			case "13", "14", "15", "16", "17" -> Severity.ELEVATED;
			default -> goldsteinScale != null && goldsteinScale <= ELEVATED_MAX_GOLDSTEIN
					? Severity.ELEVATED : Severity.LOW;
		};
	}
}
