package adperf.io;

import static org.junit.jupiter.api.Assertions.assertEquals;

import adperf.domain.AdRecord;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvReaderTest {
    @TempDir Path dir;

    private List<AdRecord> read(String content) throws IOException {
        List<AdRecord> records = new ArrayList<>();
        Path input = Files.writeString(dir.resolve("in.csv"), content);
        CsvReader.read(input, records::add, new PrintStream(new ByteArrayOutputStream()));
        return records;
    }

    @Test
    void parsesSpendExactlyIntoMicros() throws IOException {
        List<AdRecord> records = read(CsvReader.HEADER + "\n"
                + "A,2025-01-01,1,1,45.5,1\n"
                + "B,2025-01-01,1,1,12,1\n"
                + "C,2025-01-01,1,1,0.000001,1\n");

        assertEquals(List.of(45_500_000L, 12_000_000L, 1L),
                records.stream().map(AdRecord::spendMicros).toList());
    }

    @Test
    void acceptsByteOrderMarkAndWindowsLineEndings() throws IOException {
        List<AdRecord> records = read("\uFEFF" + CsvReader.HEADER + "\r\nA,2025-01-01,100,10,1.25,2\r\n");

        assertEquals(List.of(new AdRecord("A", 100, 10, 1_250_000, 2)), records);
    }
}
