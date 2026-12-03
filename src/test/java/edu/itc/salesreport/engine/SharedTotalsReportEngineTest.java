package edu.itc.salesreport.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.itc.salesreport.ingest.SalesDataGenerator;
import edu.itc.salesreport.model.MonthlyReport;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.YearMonth;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SharedTotalsReportEngineTest {
    static final YearMonth MONTH = YearMonth.of(2026, 9);

    @TempDir
    static Path dataDir;
    static MonthlyReport expected;

    @BeforeAll
    static void generate() throws IOException {
        new SalesDataGenerator().generate(MONTH, 300, 42L, dataDir);
        // one invalid row, so that the anomalies are compared as well
        Files.writeString(dataDir.resolve("2026-09/PNH-2026-09-05.csv"),
                "PNH,2026-09-05,PNH-999999,SKU-1001,Jasmine Rice 5kg,Grocery,0,6.50,0.00,CASH\n",
                StandardOpenOption.APPEND);
        expected = new SequentialReportEngine().generate(MONTH, dataDir);
    }

    @Test
    void fiftyRunsEqualTheSequentialReport() {
        assertEquals(1, expected.anomalies().size(), "the invalid row is reported");
        for (int run = 1; run <= 50; run++) {
            SharedTotalsReportEngine engine = new SharedTotalsReportEngine(8, 4);
            MonthlyReport actual = engine.generate(MONTH, dataDir);
            assertEquals(expected.branches(), actual.branches(), "branches, run " + run);
            assertEquals(expected.chain(), actual.chain(), "chain, run " + run);
            assertEquals(expected.anomalies(), actual.anomalies(), "anomalies, run " + run);
            assertTrue(engine.peakOpenFiles() <= 4,
                    "peak open files " + engine.peakOpenFiles());
        }
    }

    @Test
    void poolEngineFromLab04StillMatches() {
        assertEquals(expected, new PoolReportEngine(8).generate(MONTH, dataDir));
    }
}
