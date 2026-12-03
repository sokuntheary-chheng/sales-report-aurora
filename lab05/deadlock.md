# Deadlock: two clerks, two ledgers

Reproduced with `DeadlockDemo broken` (printed `clerks still running: deadlock?`), dump taken with `jcmd <pid> Thread.print`: see `deadlock-dump.txt`.

From the dump:

```text
Found one Java-level deadlock:
=============================
"clerk-PNH-to-REP":
  waiting to lock monitor 0x0000026e5391f710 (object 0x0000000715347228, a edu.itc.salesreport.engine.BranchLedger),
  which is held by "clerk-REP-to-PNH"

"clerk-REP-to-PNH":
  waiting to lock monitor 0x0000026e5391fd90 (object 0x0000000715420088, a edu.itc.salesreport.engine.BranchLedger),
  which is held by "clerk-PNH-to-REP"
```

Matching the addresses: the ledger of PNH is `0x…5420088`, the ledger of REP is `0x…5347228`.

| Thread | State | Holds | Waits for | Source line |
|---|---|---|---|---|
| `clerk-PNH-to-REP` | BLOCKED (on object monitor) | `0x…5420088` (PNH, its `from`) | `0x…5347228` (REP, its `to`) | `RevenueCorrections.moveBroken` line 19, `synchronized (to)` (called from `DeadlockDemo` line 19) |
| `clerk-REP-to-PNH` | BLOCKED (on object monitor) | `0x…5347228` (REP, its `from`) | `0x…5420088` (PNH, its `to`) | `RevenueCorrections.moveBroken` line 19, `synchronized (to)` (called from `DeadlockDemo` line 28) |

Each thread holds the lock the other one needs: a cycle, so neither can ever continue (the JVM also reports "Found 1 deadlock").

## The fix: a global lock order

`RevenueCorrections.move` always locks the ledger with the alphabetically smaller branch code first (`first`/`second` chosen with `compareTo`), whatever the direction of the move. Both clerks then ask for PNH first and REP second, so a cycle is impossible: the second clerk simply waits at the first lock. The `add` calls are unchanged.

Result: `DeadlockDemo fixed` finishes with `done: PNH 1000.00, REP 1000.00, sum 2000.00`, and `RevenueCorrectionsTest` passes (with a 10 s `assertTimeoutPreemptively`).
