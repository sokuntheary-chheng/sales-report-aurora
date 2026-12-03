package edu.itc.salesreport.engine;

import edu.itc.salesreport.model.MonthlyReport;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.YearMonth;

/** The one-thread reference engine: every concurrent engine must equal it. */
public final class SequentialReportEngine implements ReportEngine {

    @Override
    public MonthlyReport generate(YearMonth month, Path dataDir) {
        try {
            MonthAggregator total = new MonthAggregator();
            for (Path file : DataFiles.list(month, dataDir)) {
                DataFiles.parse(DataFiles.read(file), total);
            }
            return total.toReport(month);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
