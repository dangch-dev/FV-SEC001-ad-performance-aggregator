package adperf.domain;

/** One valid input row. Spend is in micro-dollars (1e-6 USD) to avoid floating-point drift. */
public record AdRecord(String campaignId, long impressions, long clicks, long spendMicros, long conversions) {
}
