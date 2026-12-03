package adperf.aggregator;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adperf.domain.AdRecord;
import adperf.domain.CampaignTotals;
import java.util.List;
import org.junit.jupiter.api.Test;

class AggregatorTest {
    private final Aggregator aggregator = new Aggregator();

    private void add(String id, long impressions, long clicks, long spendMicros, long conversions) {
        aggregator.add(new AdRecord(id, impressions, clicks, spendMicros, conversions));
    }

    private static List<String> ids(List<CampaignTotals> totals) {
        return totals.stream().map(CampaignTotals::campaignId).toList();
    }

    @Test
    void sumsEveryMetricPerCampaign() {
        add("A", 10, 2, 100_000, 1);
        add("A", 20, 3, 200_000, 4);

        CampaignTotals a = aggregator.totals().iterator().next();
        assertEquals(30, a.impressions());
        assertEquals(5, a.clicks());
        assertEquals(300_000, a.spendMicros()); // 0.1 + 0.2 is exactly 0.3
        assertEquals(5, a.conversions());
    }

    @Test
    void equalRatiosFromDifferentTotalsTieAndFallBackToId() {
        add("B", 200, 20, 20_000_000, 4);
        add("A", 100, 10, 10_000_000, 2);

        assertEquals(List.of("A", "B"), ids(Rankings.topByCtr(aggregator.totals())));
        assertEquals(List.of("A", "B"), ids(Rankings.topByCpa(aggregator.totals())));
    }

    @Test
    void ratiosOfVeryLargeTotalsCompareWithoutOverflow() {
        add("LOW", 1_000_000_000_000L, 10_000_000_000L, 1, 1);
        add("HIGH", 1_000_000_000_000L, 10_000_000_001L, 1, 1);

        assertEquals(List.of("HIGH", "LOW"), ids(Rankings.topByCtr(aggregator.totals())));
    }
}
