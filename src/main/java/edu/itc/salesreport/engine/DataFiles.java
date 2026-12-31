package edu.itc.salesreport.engine;

import edu.itc.salesreport.ingest.CsvTransactionParser;
import edu.itc.salesreport.ingest.InvalidRowException;
import edu.itc.salesreport.ingest.TransactionParser;
import edu.itc.salesreport.model.SaleTransaction;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Finds, reads and parses the branch files of one month. Stateless, so thread-safe. */
public final class DataFiles {

    private static final Pattern BRANCH_FILE =
            Pattern.compile("(PNH|REP|BTB)-\\d{4}-\\d{2}-\\d{2}\\.csv");
    private static final TransactionParser PARSER = new CsvTransactionParser();

    private DataFiles() {
    }

    /** Every branch file of the month, sorted by name. */
    public static List<Path> list(YearMonth month, Path dataDir) throws IOException {
        return list(month, dataDir, null);
    }

    /** The files of one branch (all branches when {@code branch} is null). */
    public static List<Path> list(YearMonth month, Path dataDir, String branch)
            throws IOException {
        Path dir = dataDir.resolve(month.toString());
        if (!Files.isDirectory(dir)) {
            throw new NoSuchFileException(dir.toString());
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(p -> {
                        String name = p.getFileName().toString();
                        return BRANCH_FILE.matcher(name).matches()
                                && (branch == null || name.startsWith(branch + "-"));
                    })
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .toList();
        }
    }

    /** The I/O step: reads one file; a file with a wrong header is an IOException. */
    public static FileContent read(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !CsvTransactionParser.HEADER.equals(lines.get(0).strip())) {
            throw new IOException("bad header in " + file.getFileName());
        }
        return new FileContent(file, lines);
    }

    /** The CPU step: parses the rows into the aggregator of the calling thread. */
    public static void parse(FileContent content, MonthAggregator agg) {
        String name = content.file().getFileName().toString();
        Set<String> receipts = new HashSet<>();      // receipt numbers restart every day
        List<String> lines = content.lines();
        for (int i = 1; i < lines.size(); i++) {
            try {
                SaleTransaction row = PARSER.parse(lines.get(i));
                agg.add(row, receipts.add(row.receiptNo()));
            } catch (InvalidRowException e) {
                agg.reject(name + ":" + (i + 1) + " " + e.getMessage());
            }
        }
    }

    /** Lab-06: the day files of one branch, sorted by date. */
    public static List<Path> files(YearMonth month, Path dataDir, String branch) {
        try {
            return list(month, dataDir, branch);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Lab-06: all lines of a file except the header. */
    public static List<String> dataRows(Path file) {
        try {
            List<String> all = Files.readAllLines(file, StandardCharsets.UTF_8);
            return all.subList(1, all.size());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Lab-06: reads, parses and adds up one day file. */
    public static BranchTotals totalsOf(Path file) {
        return BranchTotals.fromRows(dataRows(file));
    }

    /** Reads and parses one file into a new aggregator. */
    public static MonthAggregator aggregateFile(Path file) throws IOException {
        MonthAggregator agg = new MonthAggregator();
        parse(read(file), agg);
        return agg;
    }
}
