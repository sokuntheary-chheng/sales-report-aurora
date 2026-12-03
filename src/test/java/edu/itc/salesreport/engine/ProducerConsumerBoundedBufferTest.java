package edu.itc.salesreport.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.itc.salesreport.ingest.SalesDataGenerator;
import edu.itc.salesreport.model.MonthlyReport;
import java.io.IOException;
import java.nio.file.Path;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/** The producer-consumer engine now runs on BoundedBuffer: still equal to sequential. */
@Timeout(20)
class ProducerConsumerBoundedBufferTest {
    static final YearMonth MONTH = YearMonth.of(2026, 9);

    @TempDir
    Path data;

    @Test
    void reportEqualsSequential() throws IOException {
        new SalesDataGenerator().generate(MONTH, 300, 42L, data);
        MonthlyReport expected = new SequentialReportEngine().generate(MONTH, data);
        assertEquals(expected, new ProducerConsumerReportEngine(4, 4).generate(MONTH, data));
        assertEquals(expected, new ProducerConsumerReportEngine(1, 1).generate(MONTH, data));
    }
}
