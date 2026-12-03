package adperf.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import adperf.io.CsvReader;
import adperf.io.ReportWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** End-to-end tests through the CLI: CSV in, report files and exit code out. */
class MainTest {
    @TempDir Path dir;

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private int run(String... args) {
        return Main.run(args, new PrintStream(out), new PrintStream(err));
    }

    private int runOn(String content) throws IOException {
        Path input = Files.writeString(dir.resolve("in.csv"), content);
        return run("--input", input.toString(), "--output", dir.resolve("out").toString());
    }

    private void aggregate(String rows) throws IOException {
        assertEquals(Main.EXIT_OK, runOn(CsvReader.HEADER + "\n" + rows), err.toString());
    }

    private List<String> report(String name) throws IOException {
        List<String> lines = Files.readAllLines(dir.resolve("out").resolve(name));
        assertEquals(ReportWriter.HEADER, lines.getFirst());
        return lines.subList(1, lines.size());
    }

    @Test
    void aggregatesFormatsAndRanks() throws IOException {
        aggregate("""
                CMP001,2025-01-01,12000,300,45.50,12
                CMP002,2025-01-01,8000,120,28.00,4
                CMP001,2025-01-02,14000,340,48.20,15
                CMP003,2025-01-01,5000,60,15.00,3
                CMP002,2025-01-02,8500,150,31.00,5
                """);

        assertEquals(List.of(
                "CMP001,26000,640,93.70,27,0.0246,3.47",
                "CMP002,16500,270,59.00,9,0.0164,6.56",
                "CMP003,5000,60,15.00,3,0.0120,5.00"), report("top10_ctr.csv"));
        assertEquals(List.of(
                "CMP001,26000,640,93.70,27,0.0246,3.47",
                "CMP003,5000,60,15.00,3,0.0120,5.00",
                "CMP002,16500,270,59.00,9,0.0164,6.56"), report("top10_cpa.csv"));
    }

    @Test
    void summaryListsEveryCampaignOrderedById() throws IOException {
        StringBuilder rows = new StringBuilder();
        for (int i = 12; i >= 1; i--) {
            rows.append("C%02d,2025-01-01,0,0,1.00,0\n".formatted(i));
        }
        aggregate(rows.toString());

        List<String> lines = report("campaign_summary.csv");
        assertEquals(12, lines.size());
        assertEquals("C01,0,0,1.00,0,,", lines.getFirst());
        assertEquals("C12,0,0,1.00,0,,", lines.getLast());
    }

    @Test
    void padsRatiosToFixedDecimals() throws IOException {
        aggregate("A,2025-01-01,100,5,100,5\n");

        assertEquals(List.of("A,100,5,100.00,5,0.0500,20.00"), report("top10_ctr.csv"));
    }

    @Test
    void spendSumsWithoutFloatingPointDrift() throws IOException {
        aggregate("A,2025-01-01,1,1,0.10,1\n".repeat(1000));

        assertEquals(List.of("A,1000,1000,100.00,1000,1.0000,0.10"), report("top10_ctr.csv"));
    }

    @Test
    void zeroConversionsLeavesCpaEmptyAndExcludesFromCpaRanking() throws IOException {
        aggregate("""
                A,2025-01-01,1000,100,10.00,0
                B,2025-01-01,1000,50,10.00,5
                """);

        assertEquals(List.of("A,1000,100,10.00,0,0.1000,", "B,1000,50,10.00,5,0.0500,2.00"),
                report("top10_ctr.csv"));
        assertEquals(List.of("B,1000,50,10.00,5,0.0500,2.00"), report("top10_cpa.csv"));
    }

    @Test
    void zeroImpressionsIsExcludedFromCtrAndHasEmptyCtrInCpaReport() throws IOException {
        aggregate("A,2025-01-01,0,0,5.00,1\n");

        assertEquals(List.of(), report("top10_ctr.csv"));
        assertEquals(List.of("A,0,0,5.00,1,,5.00"), report("top10_cpa.csv"));
    }

    @Test
    void ranksByExactRatioNotByRoundedValue() throws IOException {
        aggregate("""
                A,2025-01-01,1000000,27500,1.00,1
                B,2025-01-01,1000000,27501,1.00,1
                """);

        assertTrue(report("top10_ctr.csv").getFirst().startsWith("B,"));
    }

    @Test
    void tiesAreOrderedByCampaignIdAndOutputIsLimitedToTen() throws IOException {
        StringBuilder rows = new StringBuilder();
        for (int i = 12; i >= 1; i--) {
            rows.append("C%02d,2025-01-01,100,10,10.00,2\n".formatted(i));
        }
        aggregate(rows.toString());

        for (String name : List.of("top10_ctr.csv", "top10_cpa.csv")) {
            List<String> lines = report(name);
            assertEquals(10, lines.size());
            assertTrue(lines.getFirst().startsWith("C01,"));
            assertTrue(lines.getLast().startsWith("C10,"));
        }
    }

    @Test
    void malformedRowsAreSkippedCountedAndReported() throws IOException {
        aggregate("""
                GOOD,2025-01-01,100,10,1.00,1

                ,2025-01-01,100,10,1.00,1
                MISSING,2025-01-01,100,10,1.00
                EXTRA,2025-01-01,100,10,1.00,1,9
                TEXT,2025-01-01,abc,10,1.00,1
                NEGATIVE,2025-01-01,100,-10,1.00,1
                EXPONENT,2025-01-01,100,10,1e3,1
                PRECISE,2025-01-01,100,10,1.1234567,1
                DOT,2025-01-01,100,10,1.,1
                DATE,01/01/2025,100,10,1.00,1
                HUGE,2025-01-01,9999999999999999999,10,1.00,1
                """);

        assertTrue(out.toString().startsWith("rows=1 skipped=10 campaigns=1 "), out.toString());
        assertTrue(err.toString().contains("skipped malformed line 4"));
        assertEquals(5, err.toString().lines().count());
    }

    @Test
    void headerOnlyProducesEmptyReports() throws IOException {
        aggregate("");

        assertEquals(List.of(), report("top10_ctr.csv"));
        assertEquals(List.of(), report("top10_cpa.csv"));
    }

    @Test
    void reportsUseLfLineEndings() throws IOException {
        aggregate("A,2025-01-01,100,10,1.00,1\n");

        assertEquals(ReportWriter.HEADER + "\nA,100,10,1.00,1,0.1000,1.00\n",
                Files.readString(dir.resolve("out").resolve("top10_ctr.csv")));
    }

    @Test
    void emptyFileAndWrongHeaderAreBadInput() throws IOException {
        assertEquals(Main.EXIT_BAD_INPUT, runOn(""));
        assertEquals(Main.EXIT_BAD_INPUT, runOn("id,views\nA,1\n"));
    }

    @Test
    void totalOverflowFailsWithoutWritingReports() throws IOException {
        String rows = "A,2025-01-01,999999999999999999,1,1.00,1\n".repeat(10);

        assertEquals(Main.EXIT_IO_ERROR, runOn(CsvReader.HEADER + "\n" + rows));
        assertTrue(Files.notExists(dir.resolve("out")));
    }

    @Test
    void missingOrUnreadableInputIsIoError() {
        String output = dir.resolve("out").toString();

        assertEquals(Main.EXIT_IO_ERROR, run("--input", dir.resolve("nope.csv").toString(), "--output", output));
        assertEquals(Main.EXIT_IO_ERROR, run("--input", dir.toString(), "--output", output));
    }

    @Test
    void unusablePathsFailCleanly() throws IOException {
        assertEquals(Main.EXIT_BAD_INPUT, run("--input", "bad\0path", "--output", "out"));

        Path input = Files.writeString(dir.resolve("in.csv"), CsvReader.HEADER + "\n");
        assertEquals(Main.EXIT_IO_ERROR, run("--input", input.toString(), "--output", input.toString()));
    }

    @Test
    void fileWithOnlyMalformedRowsFailsWithoutWritingReports() throws IOException {
        assertEquals(Main.EXIT_BAD_INPUT, runOn(CsvReader.HEADER + "\nA,2025-01-01,x,1,1,1\n"));
        assertTrue(Files.notExists(dir.resolve("out")));
    }

    @Test
    void helpPrintsUsageAndSucceeds() {
        assertEquals(Main.EXIT_OK, run("--help"));
        assertTrue(out.toString().startsWith("Usage:"));
    }

    @Test
    void invalidArgumentsAreBadInput() {
        assertEquals(Main.EXIT_BAD_INPUT, run());
        assertEquals(Main.EXIT_BAD_INPUT, run("--input", "a.csv"));
        assertEquals(Main.EXIT_BAD_INPUT, run("--input", "a.csv", "--output"));
        assertEquals(Main.EXIT_BAD_INPUT, run("--bogus", "x"));
    }
}
