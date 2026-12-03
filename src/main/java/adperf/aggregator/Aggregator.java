package adperf.aggregator;

import adperf.domain.AdRecord;
import adperf.domain.CampaignTotals;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Sums rows per campaign. Memory grows with distinct campaigns, never with rows. */
public final class Aggregator {
    private final Map<String, CampaignTotals> totals = new HashMap<>();

    public void add(AdRecord record) {
        totals.computeIfAbsent(record.campaignId(), CampaignTotals::new).add(record);
    }

    public Collection<CampaignTotals> totals() {
        return totals.values();
    }

    /** Every campaign, ordered by campaign_id. */
    public List<CampaignTotals> totalsById() {
        return totals.values().stream()
                .sorted(Comparator.comparing(CampaignTotals::campaignId))
                .toList();
    }
}
