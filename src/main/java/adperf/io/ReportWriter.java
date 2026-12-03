package adperf.io;

import adperf.domain.CampaignTotals;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Writes campaigns as CSV. All numbers are formatted with exact decimal arithmetic, HALF_UP. */
public final class ReportWriter {
    public static final String HEADER =
            "campaign_id,total_impressions,total_clicks,total_spend,total_conversions,CTR,CPA";

    private ReportWriter() {
    }

    public static void write(Path file, List<CampaignTotals> rows) throws IOException {
        StringBuilder csv = new StringBuilder(HEADER).append('\n');
        for (CampaignTotals row : rows) {
            csv.append(format(row)).append('\n'); // fixed "\n": identical output on every OS
        }
        Files.writeString(file, csv, StandardCharsets.UTF_8);
    }

    private static String format(CampaignTotals t) {
        BigDecimal spend = BigDecimal.valueOf(t.spendMicros(), 6);
        // An undefined ratio is written as an empty field.
        String ctr = t.impressions() == 0 ? "" : ratio(BigDecimal.valueOf(t.clicks()), t.impressions(), 4);
        String cpa = t.conversions() == 0 ? "" : ratio(spend, t.conversions(), 2);
        return String.join(",",
                t.campaignId(),
                Long.toString(t.impressions()),
                Long.toString(t.clicks()),
                spend.setScale(2, RoundingMode.HALF_UP).toPlainString(),
                Long.toString(t.conversions()),
                ctr,
                cpa);
    }

    private static String ratio(BigDecimal numerator, long denominator, int scale) {
        return numerator.divide(BigDecimal.valueOf(denominator), scale, RoundingMode.HALF_UP).toPlainString();
    }
}
