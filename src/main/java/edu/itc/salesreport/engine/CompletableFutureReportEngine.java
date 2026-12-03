package edu.itc.salesreport.engine;

import edu.itc.salesreport.model.MonthlyReport;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Challenge: one CompletableFuture per file, combined with thenCombine. */
public final class CompletableFutureReportEngine implements ReportEngine {
    private final int threads;

    public CompletableFutureReportEngine(int threads) {
        this.threads = threads;
    }

    @Override
    public MonthlyReport generate(YearMonth month, Path dataDir) {
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            CompletableFuture<MonthAggregator> total =
                    CompletableFuture.completedFuture(new MonthAggregator());
            for (Path file : DataFiles.list(month, dataDir)) {
                CompletableFuture<MonthAggregator> part =
                        CompletableFuture.supplyAsync(() -> aggregate(file), pool);
                // the merge runs in the thread that completes the second future;
                // each step reads only the two aggregators it was given
                total = total.thenCombine(part, (sum, p) -> {
                    sum.merge(p);
                    return sum;
                });
            }
            return total.thenApply(agg -> agg.toReport(month)).join();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (CompletionException e) {           // a Supplier cannot throw IOException
            throw new IllegalStateException("a file task failed", e.getCause());
        }
    }

    private static MonthAggregator aggregate(Path file) {
        try {
            return DataFiles.aggregateFile(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);      // wrapped in a CompletionException
        }
    }
}
