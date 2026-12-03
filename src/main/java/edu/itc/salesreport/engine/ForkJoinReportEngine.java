package edu.itc.salesreport.engine;

import edu.itc.salesreport.model.MonthlyReport;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.List;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

/** Challenge: divide and conquer over the list of files (at most 2 files per leaf). */
public final class ForkJoinReportEngine implements ReportEngine {

    static final class FilesTask extends RecursiveTask<MonthAggregator> {
        private static final long serialVersionUID = 1L;
        private static final int THRESHOLD = 2;

        private final List<Path> files;

        FilesTask(List<Path> files) {
            this.files = files;
        }

        @Override
        protected MonthAggregator compute() {
            if (files.size() <= THRESHOLD) {
                MonthAggregator mine = new MonthAggregator();
                try {
                    for (Path file : files) {
                        mine.merge(DataFiles.aggregateFile(file));
                    }
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
                return mine;
            }
            int middle = files.size() / 2;
            FilesTask left = new FilesTask(files.subList(0, middle));
            FilesTask right = new FilesTask(files.subList(middle, files.size()));
            left.fork();                              // the left half runs elsewhere
            MonthAggregator result = right.compute(); // this thread does the right half
            result.merge(left.join());
            return result;
        }
    }

    @Override
    public MonthlyReport generate(YearMonth month, Path dataDir) {
        try {
            List<Path> files = DataFiles.list(month, dataDir);
            MonthAggregator total = ForkJoinPool.commonPool().invoke(new FilesTask(files));
            return total.toReport(month);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
