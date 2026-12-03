package adperf.aggregator;

import adperf.domain.CampaignTotals;
import java.math.BigInteger;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Top-10 selection on exact ratios; ties are ordered by campaign_id so output is deterministic. */
public final class Rankings {
    private static final int TOP_N = 10;

    private Rankings() {
    }

    /** Highest CTR first; campaigns without impressions are excluded. */
    public static List<CampaignTotals> topByCtr(Collection<CampaignTotals> totals) {
        Comparator<CampaignTotals> ascending = (a, b) ->
                compareRatios(a.clicks(), a.impressions(), b.clicks(), b.impressions());
        return top(totals, t -> t.impressions() > 0, ascending.reversed());
    }

    /** Lowest CPA first; campaigns without conversions are excluded. */
    public static List<CampaignTotals> topByCpa(Collection<CampaignTotals> totals) {
        Comparator<CampaignTotals> ascending = (a, b) ->
                compareRatios(a.spendMicros(), a.conversions(), b.spendMicros(), b.conversions());
        return top(totals, t -> t.conversions() > 0, ascending);
    }

    private static List<CampaignTotals> top(Collection<CampaignTotals> totals,
            Predicate<CampaignTotals> eligible, Comparator<CampaignTotals> order) {
        return totals.stream()
                .filter(eligible)
                .sorted(order.thenComparing(CampaignTotals::campaignId))
                .limit(TOP_N)
                .toList();
    }

    /** Compares n1/d1 with n2/d2 (positive denominators) by cross-multiplying, without rounding. */
    private static int compareRatios(long n1, long d1, long n2, long d2) {
        return BigInteger.valueOf(n1).multiply(BigInteger.valueOf(d2))
                .compareTo(BigInteger.valueOf(n2).multiply(BigInteger.valueOf(d1)));
    }
}
