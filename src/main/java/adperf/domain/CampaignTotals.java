package adperf.domain;

/** Running totals of one campaign. */
public final class CampaignTotals {
    private final String campaignId;
    private long impressions;
    private long clicks;
    private long spendMicros;
    private long conversions;

    public CampaignTotals(String campaignId) {
        this.campaignId = campaignId;
    }

    /** Overflow throws instead of wrapping into wrong totals. */
    public void add(AdRecord record) {
        impressions = Math.addExact(impressions, record.impressions());
        clicks = Math.addExact(clicks, record.clicks());
        spendMicros = Math.addExact(spendMicros, record.spendMicros());
        conversions = Math.addExact(conversions, record.conversions());
    }

    public String campaignId() {
        return campaignId;
    }

    public long impressions() {
        return impressions;
    }

    public long clicks() {
        return clicks;
    }

    public long spendMicros() {
        return spendMicros;
    }

    public long conversions() {
        return conversions;
    }
}
