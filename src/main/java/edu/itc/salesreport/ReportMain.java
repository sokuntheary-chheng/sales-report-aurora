package edu.itc.salesreport;

import edu.itc.salesreport.engine.SequentialReportEngine;
import edu.itc.salesreport.model.BranchSummary;
import edu.itc.salesreport.model.MonthlyReport;

import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Runs the one-thread engine: {@code ReportMain <dataDir> <yyyy-MM>}. */
public final class ReportMain {

    private ReportMain() {
    }

    public static void main(String[] args) {
        Path dataDir = Path.of(args.length > 0 ? args[0] : "data");
        YearMonth month = args.length > 1 ? YearMonth.parse(args[1]) : YearMonth.of(2026, 9);
        long start = System.currentTimeMillis();
        MonthlyReport report = new SequentialReportEngine().generate(month, dataDir);
        long ms = System.currentTimeMillis() - start;

        List<BranchSummary> lines = new ArrayList<>(report.branches());
        lines.add(report.chain());
        for (BranchSummary s : lines) {
            System.out.printf(Locale.ROOT, "%-5s revenue %11s  discounts %9s  receipts %,8d  basket %s%n",
                    s.branch().equals("ALL") ? "CHAIN" : s.branch(), s.revenue(),
                    s.discounts(), s.receipts(), s.averageBasket());
        }
        System.out.println("anomalies: " + report.anomalies().size() + ", time: " + ms + " ms");
    }
}
