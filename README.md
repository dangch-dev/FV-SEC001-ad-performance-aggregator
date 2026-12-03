# Ad Performance Aggregator

Command-line tool that streams a ~1 GB ad-performance CSV once, aggregates it per campaign, and writes the per-campaign summary plus the top 10 campaigns by highest CTR and by lowest CPA.

## Setup and run

Requires JDK 21+ and Maven 3.9+.

```bash
mvn clean package          # compiles with lint, runs tests, builds the jar
unzip ad_data.csv.zip
java -jar target/ad-aggregator.jar --input ad_data.csv --output results/
```

Both options are required. The output directory is created if missing and receives three files with the same columns:

| File | Content |
|---|---|
| `campaign_summary.csv` | Task 1: totals, CTR and CPA of every campaign, ordered by `campaign_id` |
| `top10_ctr.csv` | Task 2A: 10 highest CTR |
| `top10_cpa.csv` | Task 2B: 10 lowest CPA |

On completion one line is printed:

```
rows=26843544 skipped=0 campaigns=50 elapsed=7.02s peakHeap=42.5MB
```

Exit codes: `0` success, `1` I/O error (missing or unreadable file, unwritable output, total overflow), `2` bad arguments, empty file, unexpected header, or no valid data row. `--help` prints the usage.

### Docker

```bash
docker build -t ad-aggregator .
docker run --rm -v "$PWD:/data" ad-aggregator --input /data/ad_data.csv --output /data/results
```

The image (Alpine plus a `jlink` runtime) runs as a non-root user. On Linux, add `--user "$(id -u):$(id -g)"` so it can write into the mounted directory.

## Architecture

```
adperf/
├── cli/         Main                    arguments, exit codes, runtime metrics
├── io/          CsvReader, ReportWriter streaming parse and CSV output
├── domain/      AdRecord, CampaignTotals
└── aggregator/  Aggregator, Rankings    per-campaign sums and top-10 selection
```

Dependencies point one way: `cli` → `io`, `aggregator` → `domain`.

## Key engineering decisions

- **Streaming I/O.** One pass through a `BufferedReader` with a 1 MB buffer. Only per-campaign totals are kept, so memory grows with the number of campaigns, not rows. Fields are split with `indexOf`, without regex.
- **Exact money.** `spend` is parsed directly into integer micro-dollars (1e-6 USD) and summed as `long`. Overflow stops the run instead of writing wrong numbers.
- **Exact ratios.** Ranking compares ratios by `BigInteger` cross-multiplication; output is formatted with `BigDecimal`, `HALF_UP` (CTR 4 decimals, spend and CPA 2). Many campaigns display the same 4-decimal CTR, but their order reflects the exact ratio.
- **Deterministic ties.** Equal ratios are ordered by `campaign_id` ascending.

### Edge cases

| Case | Behaviour |
|---|---|
| Missing or unreadable input | Error, exit `1` |
| Empty file or different header | Error, exit `2` (a UTF-8 BOM and CRLF line endings are accepted) |
| Header only | All reports contain only the header |
| Every data row malformed | Error, exit `2`; no report is written |
| Wrong column count, empty `campaign_id`, non-numeric or negative value, date not shaped `YYYY-MM-DD` | Row skipped and counted; first 5 reported on stderr |
| `spend` in exponent notation or with more than 6 decimals | Row skipped |
| Blank line | Ignored |
| `clicks > impressions` | Accepted; the challenge does not forbid it |
| `impressions = 0` | Excluded from the CTR ranking; CTR left empty elsewhere |
| `conversions = 0` | CPA left empty; excluded from the CPA ranking |

Not supported: quoted CSV fields containing commas (the given schema does not need them).

## Libraries used

- Runtime: Java standard library only.
- Tests: JUnit 5.
- Lint: `javac -Xlint:all` with warnings failing the build.

## Benchmark

**Dataset:** official `ad_data.csv`, 1,043,304,870 bytes, 26,843,544 data rows, 50 campaigns, 0 skipped. Single-threaded, run with `-Xmx64m`.

| Run | Elapsed | Peak heap | Peak process memory (working set) |
|---|---|---|---|
| 1 | 7.02 s | 42.5 MB | 87.0 MB |
| 2 | 8.03 s | 42.6 MB | 94.4 MB |
| 3 | 8.94 s | 42.6 MB | 90.1 MB |

Other runs took as little as 5.0 s, so expect noticeable variance. Peak heap is reported by the program (sum of heap pool peaks); the working set was sampled externally every 50 ms.

## Scaling

Only the 1 GB file has been measured. Everything below is an estimate or a plan, not a result.

**100 GB on the current single-threaded version** should still complete: memory depends on the number of campaigns, not file size. Assuming roughly linear time from the 1 GB runs (about 5–11 s), expect about 8–18 minutes, possibly more once the file no longer fits in the OS cache. At this dataset's spend per campaign, `long` micro-dollar totals stay far from overflow.

| Situation | Next step |
|---|---|
| 10–100 GB on one machine, time matters | Split the file into byte ranges aligned to line breaks, one `Aggregator` per thread, merge, then rank. Sums can be merged in any order. Measure first: the gain depends on whether CPU or disk is the limit. |
| Too many distinct campaigns for RAM | Hash-partition rows by `campaign_id` to disk and aggregate one partition at a time. |
| Terabytes, recurring jobs | A distributed engine (e.g. Spark) or a columnar warehouse. |

Multi-threading is intentionally not implemented: the single-threaded version meets the 1 GB requirement with simpler code.
