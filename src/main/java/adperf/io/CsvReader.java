package adperf.io;

import adperf.domain.AdRecord;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/** Streams the input CSV, handing each valid row to a consumer. Never holds more than one row. */
public final class CsvReader {
    public static final String HEADER = "campaign_id,date,impressions,clicks,spend,conversions";
    private static final int MAX_WARNINGS = 5;
    private static final int BUFFER_CHARS = 1 << 20;
    private static final int FRACTION_DIGITS = 6;
    private static final long MICROS_PER_UNIT = 1_000_000L;

    public record Stats(long accepted, long skipped) {
    }

    private CsvReader() {
    }

    /**
     * Malformed rows are skipped, counted, and the first few reported on {@code err}.
     *
     * @throws IOException              if the file is missing or unreadable
     * @throws IllegalArgumentException if the file is empty or the header differs
     */
    public static Stats read(Path input, Consumer<AdRecord> consumer, PrintStream err) throws IOException {
        long accepted = 0;
        long skipped = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(Files.newInputStream(input), StandardCharsets.UTF_8), BUFFER_CHARS)) {
            checkHeader(reader.readLine());
            long lineNumber = 1;
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isEmpty()) {
                    continue;
                }
                AdRecord record = parse(line);
                if (record != null) {
                    consumer.accept(record);
                    accepted++;
                } else if (++skipped <= MAX_WARNINGS) {
                    err.println("warn: skipped malformed line " + lineNumber + ": " + line);
                }
            }
        }
        return new Stats(accepted, skipped);
    }

    private static void checkHeader(String header) {
        if (header == null) {
            throw new IllegalArgumentException("input file is empty");
        }
        String withoutBom = header.startsWith("\uFEFF") ? header.substring(1) : header;
        if (!withoutBom.equals(HEADER)) {
            throw new IllegalArgumentException("unexpected header, expected: " + HEADER);
        }
    }

    /** Returns null for a malformed row. Hand-written with indexOf: this runs once per row of ~1 GB. */
    private static AdRecord parse(String line) {
        int c1 = line.indexOf(',');
        int c2 = c1 < 0 ? -1 : line.indexOf(',', c1 + 1);
        int c3 = c2 < 0 ? -1 : line.indexOf(',', c2 + 1);
        int c4 = c3 < 0 ? -1 : line.indexOf(',', c3 + 1);
        int c5 = c4 < 0 ? -1 : line.indexOf(',', c4 + 1);
        if (c1 == 0 || c5 < 0 || line.indexOf(',', c5 + 1) >= 0 || !isDateShaped(line, c1 + 1, c2)) {
            return null;
        }
        long impressions = parseCount(line, c2 + 1, c3);
        long clicks = parseCount(line, c3 + 1, c4);
        long spendMicros = parseMicros(line, c4 + 1, c5);
        long conversions = parseCount(line, c5 + 1, line.length());
        if (impressions < 0 || clicks < 0 || spendMicros < 0 || conversions < 0) {
            return null;
        }
        return new AdRecord(line.substring(0, c1), impressions, clicks, spendMicros, conversions);
    }

    /** YYYY-MM-DD shape only; no aggregate uses the date. */
    private static boolean isDateShaped(String s, int from, int to) {
        if (to - from != 10) {
            return false;
        }
        for (int i = 0; i < 10; i++) {
            char c = s.charAt(from + i);
            boolean valid = i == 4 || i == 7 ? c == '-' : c >= '0' && c <= '9';
            if (!valid) {
                return false;
            }
        }
        return true;
    }

    /** Non-negative integer in s[from, to), or -1 if empty, non-numeric or longer than 18 digits. */
    private static long parseCount(String s, int from, int to) {
        if (from >= to || to - from > 18) {
            return -1;
        }
        long value = 0;
        for (int i = from; i < to; i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') {
                return -1;
            }
            value = value * 10 + (c - '0');
        }
        return value;
    }

    /** Plain non-negative decimal (max 12 integer, 6 fraction digits) as micro-units, or -1. */
    private static long parseMicros(String s, int from, int to) {
        int dot = s.indexOf('.', from);
        boolean hasFraction = dot >= 0 && dot < to;
        int wholeEnd = hasFraction ? dot : to;
        int fractionLength = hasFraction ? to - dot - 1 : 0;
        if (wholeEnd - from > 12 || hasFraction && (fractionLength < 1 || fractionLength > FRACTION_DIGITS)) {
            return -1;
        }
        long whole = parseCount(s, from, wholeEnd);
        long fraction = hasFraction ? parseCount(s, dot + 1, to) : 0;
        if (whole < 0 || fraction < 0) {
            return -1;
        }
        for (int i = fractionLength; i < FRACTION_DIGITS; i++) {
            fraction *= 10;
        }
        return whole * MICROS_PER_UNIT + fraction;
    }
}
