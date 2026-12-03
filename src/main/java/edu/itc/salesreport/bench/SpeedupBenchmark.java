package edu.itc.salesreport.bench;

import edu.itc.salesreport.engine.CompletableFutureReportEngine;
import edu.itc.salesreport.engine.ForkJoinReportEngine;
import edu.itc.salesreport.engine.PoolReportEngine;
import edu.itc.salesreport.engine.ProducerConsumerReportEngine;
import edu.itc.salesreport.engine.ReportEngine;
import edu.itc.salesreport.engine.SequentialReportEngine;
import edu.itc.salesreport.engine.VirtualThreadReportEngine;
import edu.itc.salesreport.model.MonthlyReport;

import java.nio.file.Path;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Lab-04 Task 5: for each engine, 1 warm-up run, then the median of 5 runs. */
public final class SpeedupBenchmark {
    static final YearMonth MONTH = YearMonth.of(2026, 9);
    /** The data folder; override with {@code -Ddata=<folder>} (default: data). */
    static final Path DATA = Path.of(System.getProperty("data", "data"));
    static MonthlyReport expected;

    private SpeedupBenchmark() {
    }

    static long medianMillis(ReportEngine engine) {
        engine.generate(MONTH, DATA);                    // 1 warm-up run
        long[] times = new long[5];
        for (int i = 0; i < times.length; i++) {
            long start = System.nanoTime();
            MonthlyReport report = engine.generate(MONTH, DATA);
            times[i] = (System.nanoTime() - start) / 1_000_000;
            if (!report.equals(expected)) {              // fast but wrong?
                throw new IllegalStateException(engine + " gave a wrong report");
            }
        }
        Arrays.sort(times);
        return times[2];                                 // the median
    }

    public static void main(String[] args) {
        int cores = Runtime.getRuntime().availableProcessors();
        System.out.println("logical CPUs: " + cores + ", Java " + Runtime.version());
        expected = new SequentialReportEngine().generate(MONTH, DATA);
        for (int i = 0; i < 3; i++) {                    // warm up the JVM
            new SequentialReportEngine().generate(MONTH, DATA);
        }

        Map<String, ReportEngine> engines = new LinkedHashMap<>();
        engines.put("sequential", new SequentialReportEngine());
        for (int n : new int[] {1, 2, 4, 8}) {
            String name = "pool, " + n + (n == 1 ? " thread" : " threads");
            engines.put(name, new PoolReportEngine(n));
        }
        engines.put("pool, " + cores + " threads (= cores)", new PoolReportEngine(cores));
        engines.put("virtual threads", new VirtualThreadReportEngine());
        engines.put("producer-consumer, 4 consumers", new ProducerConsumerReportEngine(4, 8));
        engines.put("fork/join (challenge)", new ForkJoinReportEngine());
        engines.put("CompletableFuture (challenge)", new CompletableFutureReportEngine(cores));

        long base = -1;
        System.out.println("| Engine | Median (ms) | Speed-up |");
        System.out.println("|---|---:|---:|");
        for (Map.Entry<String, ReportEngine> e : engines.entrySet()) {
            long ms = medianMillis(e.getValue());
            if (base < 0) base = ms;                     // the first one: sequential
            System.out.printf(Locale.ROOT, "| %s | %d | %.1f |%n",
                    e.getKey(), ms, (double) base / ms);
        }
    }
}
