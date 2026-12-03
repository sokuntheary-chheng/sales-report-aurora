package edu.itc.salesreport.engine;

import edu.itc.salesreport.model.SaleTransaction;

/**
 * Thread-safe wrapper around the (not thread-safe) MonthAggregator of one branch.
 * Guard: every access to "acc" holds the lock of "this".
 */
public final class SharedBranchTotals {
    private final MonthAggregator acc = new MonthAggregator();   // guarded by this

    /** Many file tasks call this at the same time. */
    public synchronized void add(SaleTransaction row, boolean newReceipt) {
        acc.add(row, newReceipt);
    }

    /** A private copy: the caller may use it without the lock. */
    public synchronized MonthAggregator copy() {
        MonthAggregator copy = new MonthAggregator();
        copy.merge(acc);
        return copy;
    }
}
