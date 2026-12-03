package edu.itc.salesreport.engine;

import edu.itc.salesreport.ingest.CsvTransactionParser;
import edu.itc.salesreport.model.BranchSummary;
import edu.itc.salesreport.model.MonthlyReport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The reference engine on a tiny data set whose figures are computed by hand. */
class SequentialReportEngineTest {
    static final YearMonth MONTH = YearMonth.of(2026, 9);
    @TempDir static Path data;
    static MonthlyReport report;

    @BeforeAll
    static void write() throws IOException {
        Path dir = Files.createDirectories(data.resolve("2026-09"));
        // PNH day 1: receipt 1 has two lines, receipt 2 one line, one invalid row
        Files.writeString(dir.resolve("PNH-2026-09-01.csv"), CsvTransactionParser.HEADER + "\n"
                + "PNH,2026-09-01,PNH-000001,SKU-1001,Jasmine Rice 5kg,Grocery,2,6.50,1.00,CASH\n"
                + "PNH,2026-09-01,PNH-000001,SKU-2001,Cola 330ml,Beverages,1,0.80,0.00,KHQR\n"
                + "PNH,2026-09-01,PNH-000002,SKU-1001,Jasmine Rice 5kg,Grocery,1,6.50,0.00,CARD\n"
                + "PNH,2026-09-01,PNH-000003,SKU-1001,Jasmine Rice 5kg,Grocery,0,6.50,0.00,CARD\n");
        // REP day 1: receipt numbers restart every day, so the same number is a new receipt
        Files.writeString(dir.resolve("REP-2026-09-01.csv"), CsvTransactionParser.HEADER + "\n"
                + "REP,2026-09-01,REP-000001,SKU-2001,Cola 330ml,Beverages,3,0.80,0.00,CASH\n");
        Files.writeString(dir.resolve("REP-2026-09-02.csv"), CsvTransactionParser.HEADER + "\n"
                + "REP,2026-09-02,REP-000001,SKU-2001,Cola 330ml,Beverages,1,0.80,0.00,CASH\n");
        report = new SequentialReportEngine().generate(MONTH, data);
    }

    @Test
    void revenueDiscountsAndReceiptsOfOneBranch() {
        BranchSummary pnh = report.branches().get(0);
        assertEquals("PNH", pnh.branch());
        // (2 x 6.50 - 1.00) + 0.80 + 6.50 = 19.30
        assertEquals(new BigDecimal("19.30"), pnh.revenue());
        assertEquals(new BigDecimal("1.00"), pnh.discounts());
        assertEquals(2, pnh.receipts());
        assertEquals(new BigDecimal("9.65"), pnh.averageBasket());
    }

    @Test
    void receiptNumbersRestartEveryDay() {
        BranchSummary rep = report.branches().get(1);
        assertEquals("REP", rep.branch());
        assertEquals(2, rep.receipts());
        assertEquals(new BigDecimal("3.20"), rep.revenue());
    }

    @Test
    void chainIsTheSumOfTheBranchesAndAnInvalidRowIsAnAnomaly() {
        assertEquals(new BigDecimal("22.50"), report.chain().revenue());
        assertEquals(4, report.chain().receipts());
        assertEquals(1, report.anomalies().size());
        assertTrue(report.anomalies().get(0).startsWith("PNH-2026-09-01.csv:5 "));
    }

    @Test
    void aBadHeaderEndsTheRunWithAnIoException() throws IOException {
        Path bad = Files.createDirectories(data.resolve("bad/2026-09"));
        Files.writeString(bad.resolve("BTB-2026-09-01.csv"), "garbage\n");
        UncheckedIOException e = assertThrows(UncheckedIOException.class,
                () -> new SequentialReportEngine().generate(MONTH, data.resolve("bad")));
        assertInstanceOf(IOException.class, e.getCause());
    }
}
