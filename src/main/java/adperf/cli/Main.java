package adperf.cli;

import adperf.aggregator.Aggregator;
import adperf.aggregator.Rankings;
import adperf.io.CsvReader;
import adperf.io.ReportWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

/** CLI entry point: {@code --input <ad_data.csv> --output <dir>}. */
public final class Main {
    static final int EXIT_OK = 0;
    static final int EXIT_IO_ERROR = 1;
    static final int EXIT_BAD_INPUT = 2;

    private static final String USAGE = "Usage: ad-aggregator --input <ad_data.csv> --output <output_dir>";

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length == 1 && args[0].equals("--help")) {
            out.println(USAGE);
            return EXIT_OK;
        }
        String input = null;
        String output = null;
        for (int i = 0; i + 1 < args.length; i += 2) {
            switch (args[i]) {
                case "--input" -> input = args[i + 1];
                case "--output" -> output = args[i + 1];
                default -> {
                    err.println("error: unknown argument " + args[i]);
                    err.println(USAGE);
                    return EXIT_BAD_INPUT;
                }
            }
        }
        if (args.length % 2 != 0 || input == null || output == null) {
            err.println(USAGE);
            return EXIT_BAD_INPUT;
        }

        long started = System.nanoTime();
        try {
            Path inputFile = Path.of(input); // an invalid path is an IllegalArgumentException
            Path outputDir = Path.of(output);
            Aggregator aggregator = new Aggregator();
            CsvReader.Stats stats = CsvReader.read(inputFile, aggregator::add, err);
            if (stats.accepted() == 0 && stats.skipped() > 0) {
                err.println("error: no valid data row, all " + stats.skipped() + " rows were malformed");
                return EXIT_BAD_INPUT;
            }
            Files.createDirectories(outputDir);
            ReportWriter.write(outputDir.resolve("campaign_summary.csv"), aggregator.totalsById());
            ReportWriter.write(outputDir.resolve("top10_ctr.csv"), Rankings.topByCtr(aggregator.totals()));
            ReportWriter.write(outputDir.resolve("top10_cpa.csv"), Rankings.topByCpa(aggregator.totals()));
            out.printf("rows=%d skipped=%d campaigns=%d elapsed=%.2fs peakHeap=%.1fMB%n",
                    stats.accepted(), stats.skipped(), aggregator.totals().size(),
                    (System.nanoTime() - started) / 1e9, peakHeapBytes() / (1024.0 * 1024.0));
            return EXIT_OK;
        } catch (NoSuchFileException e) {
            err.println("error: file not found: " + e.getFile());
            return EXIT_IO_ERROR;
        } catch (AccessDeniedException e) {
            err.println("error: access denied: " + e.getFile());
            return EXIT_IO_ERROR;
        } catch (IllegalArgumentException e) {
            err.println("error: " + e.getMessage());
            return EXIT_BAD_INPUT;
        } catch (IOException | ArithmeticException e) {
            err.println("error: " + e);
            return EXIT_IO_ERROR;
        }
    }

    /** Sum of per-pool peaks: an upper bound on heap use, not the process's resident memory. */
    private static long peakHeapBytes() {
        return ManagementFactory.getMemoryPoolMXBeans().stream()
                .filter(pool -> pool.getType() == MemoryType.HEAP)
                .map(MemoryPoolMXBean::getPeakUsage)
                .mapToLong(usage -> usage.getUsed())
                .sum();
    }
}
