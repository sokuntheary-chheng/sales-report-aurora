package edu.itc.salesreport.engine;

import edu.itc.salesreport.ingest.CsvTransactionParser;
import edu.itc.salesreport.ingest.InvalidRowException;
import edu.itc.salesreport.ingest.TransactionParser;
import edu.itc.salesreport.model.MonthlyReport;
import edu.itc.salesreport.model.SaleTransaction;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lab-05 output: one task per file, all tasks of a branch add their rows
 * to ONE shared, thread-safe SharedBranchTotals.
 * A CountDownLatch tells the main thread that every task is done;
 * a Semaphore allows at most maxOpenFiles files to be read at once.
 */
public final class SharedTotalsReportEngine implements ReportEngine {
    private static final TransactionParser PARSER = new CsvTransactionParser();

    private final int threads;
    private final Semaphore openFiles;                           // permits = max open files
    private final AtomicInteger open = new AtomicInteger();      // files open right now
    private final AtomicInteger peakOpen = new AtomicInteger();  // highest value of open

    public SharedTotalsReportEngine(int threads, int maxOpenFiles) {
        this.threads = threads;
        this.openFiles = new Semaphore(maxOpenFiles);
    }

    @Override
    public MonthlyReport generate(YearMonth month, Path dataDir) {
        List<Path> files;
        try {
            files = DataFiles.list(month, dataDir);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Map<String, SharedBranchTotals> branches = new ConcurrentHashMap<>();
        ConcurrentLinkedQueue<String> rejected = new ConcurrentLinkedQueue<>();
        CountDownLatch done = new CountDownLatch(files.size());
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (Path file : files) {
                pool.submit(() -> {
                    try {
                        readFile(file, branches, rejected);
                    } catch (Exception e) {
                        rejected.add(file.getFileName() + " failed: " + e);
                    } finally {
                        done.countDown();       // always, even after an error
                    }
                });
            }
            if (!done.await(60, TimeUnit.SECONDS)) {
                throw new IllegalStateException("tasks did not finish");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } finally {
            pool.shutdown();
        }
        // all tasks are done: copy the shared totals and build the report
        MonthAggregator total = new MonthAggregator();
        branches.values().forEach(b -> total.merge(b.copy()));
        rejected.forEach(total::reject);
        return total.toReport(month);               // sorts the anomalies
    }

    private void readFile(Path file, Map<String, SharedBranchTotals> branches,
            ConcurrentLinkedQueue<String> rejected)
            throws InterruptedException, IOException {
        String name = file.getFileName().toString();
        // one shared object per branch, created only once (atomic)
        SharedBranchTotals totals = branches.computeIfAbsent(
                name.substring(0, name.indexOf('-')), b -> new SharedBranchTotals());
        FileContent content;
        openFiles.acquire();                  // BEFORE the try: release only what we took
        try {
            peakOpen.accumulateAndGet(open.incrementAndGet(), Math::max);
            try {
                content = DataFiles.read(file);
            } finally {
                open.decrementAndGet();
            }
        } finally {
            openFiles.release();
        }
        Set<String> receipts = new HashSet<>();     // receipt numbers restart every day
        List<String> lines = content.lines();
        for (int i = 1; i < lines.size(); i++) {
            try {
                SaleTransaction row = PARSER.parse(lines.get(i));
                totals.add(row, receipts.add(row.receiptNo()));
            } catch (InvalidRowException e) {
                rejected.add(name + ":" + (i + 1) + " " + e.getMessage());
            }
        }
    }

    /** Highest number of files that were open at the same time. */
    public int peakOpenFiles() {
        return peakOpen.get();
    }
}
