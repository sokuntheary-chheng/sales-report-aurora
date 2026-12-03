package edu.itc.salesreport.engine;

import edu.itc.salesreport.model.BranchSummary;
import edu.itc.salesreport.model.MonthlyReport;
import edu.itc.salesreport.model.PaymentMethod;
import edu.itc.salesreport.model.ProductTotal;
import edu.itc.salesreport.model.SaleTransaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The partial figures of some files. NOT thread-safe: one thread per aggregator.
 * {@code merge} adds another aggregator into this one; {@code toReport} builds
 * the immutable report. Every figure is a sum, so the merge order never changes
 * the report (the anomalies and the top products are sorted at the end).
 */
public final class MonthAggregator {

    private static final int TOP_PRODUCTS = 10;
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private static final class Product {
        String name;
        BigDecimal revenue = ZERO;
        long quantity;
    }

    private static final class Branch {
        BigDecimal revenue = ZERO;
        BigDecimal discounts = ZERO;
        long receipts;
        final Map<String, BigDecimal> byCategory = new TreeMap<>();
        final Map<PaymentMethod, BigDecimal> byPayment = new EnumMap<>(PaymentMethod.class);
        final Map<String, Product> products = new HashMap<>();
        final Map<LocalDate, BigDecimal> daily = new TreeMap<>();

        void merge(Branch o) {
            revenue = revenue.add(o.revenue);
            discounts = discounts.add(o.discounts);
            receipts += o.receipts;
            o.byCategory.forEach((k, v) -> byCategory.merge(k, v, BigDecimal::add));
            o.byPayment.forEach((k, v) -> byPayment.merge(k, v, BigDecimal::add));
            o.daily.forEach((k, v) -> daily.merge(k, v, BigDecimal::add));
            o.products.forEach((sku, p) -> {
                Product mine = products.computeIfAbsent(sku, s -> new Product());
                mine.name = mine.name == null || p.name.compareTo(mine.name) < 0
                        ? p.name : mine.name;
                mine.revenue = mine.revenue.add(p.revenue);
                mine.quantity += p.quantity;
            });
        }
    }

    private final Map<String, Branch> branches = new TreeMap<>();
    private final List<String> rejected = new ArrayList<>();

    /** Adds one valid row; {@code newReceipt} is true for the first row of a receipt. */
    public void add(SaleTransaction row, boolean newReceipt) {
        Branch b = branches.computeIfAbsent(row.branch(), k -> new Branch());
        BigDecimal revenue = row.revenue();
        b.revenue = b.revenue.add(revenue);
        b.discounts = b.discounts.add(row.discount());
        if (newReceipt) {
            b.receipts++;
        }
        b.byCategory.merge(row.category(), revenue, BigDecimal::add);
        b.byPayment.merge(row.paymentMethod(), revenue, BigDecimal::add);
        b.daily.merge(row.date(), revenue, BigDecimal::add);
        Product p = b.products.computeIfAbsent(row.sku(), s -> new Product());
        if (p.name == null || row.productName().compareTo(p.name) < 0) {
            p.name = row.productName();          // same rule as merge: order-independent
        }
        p.revenue = p.revenue.add(revenue);
        p.quantity += row.quantity();
    }

    /** Records a row that failed validation ("file:line reason"). */
    public void reject(String message) {
        rejected.add(message);
    }

    /** Adds {@code other} into this aggregator; {@code other} is not changed. */
    public void merge(MonthAggregator other) {
        other.branches.forEach((code, b) ->
                branches.computeIfAbsent(code, k -> new Branch()).merge(b));
        rejected.addAll(other.rejected);
    }

    public MonthlyReport toReport(YearMonth month) {
        Branch chain = new Branch();
        List<BranchSummary> summaries = new ArrayList<>();
        List<String> anomalies = new ArrayList<>(rejected);
        branches.forEach((code, b) -> {
            summaries.add(summary(code, b));
            chain.merge(b);
            anomalies.addAll(dayOutliers(code, b));
        });
        Collections.sort(anomalies);
        return new MonthlyReport(month, summaries, summary("ALL", chain), anomalies);
    }

    private static BranchSummary summary(String code, Branch b) {
        List<ProductTotal> top = b.products.entrySet().stream()
                .sorted(Comparator
                        .comparing((Map.Entry<String, Product> e) -> e.getValue().revenue)
                        .reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(TOP_PRODUCTS)
                .map(e -> new ProductTotal(e.getKey(), e.getValue().name,
                        e.getValue().revenue, e.getValue().quantity))
                .toList();
        return new BranchSummary(code, b.revenue, b.discounts, b.receipts,
                b.byCategory, top, b.byPayment);
    }

    /** Days more than 3 standard deviations from the branch's daily mean. */
    private static List<String> dayOutliers(String code, Branch b) {
        List<String> out = new ArrayList<>();
        int n = b.daily.size();
        if (n < 2) {
            return out;
        }
        double mean = b.daily.values().stream().mapToDouble(BigDecimal::doubleValue).sum() / n;
        double var = b.daily.values().stream()
                .mapToDouble(v -> Math.pow(v.doubleValue() - mean, 2)).sum() / n;
        double sd = Math.sqrt(var);
        b.daily.forEach((day, v) -> {
            if (sd > 0 && Math.abs(v.doubleValue() - mean) > 3 * sd) {
                out.add(String.format("%s %s daily revenue %s is more than 3 standard"
                        + " deviations from the mean %.2f", code, day, v, mean));
            }
        });
        return out;
    }
}
