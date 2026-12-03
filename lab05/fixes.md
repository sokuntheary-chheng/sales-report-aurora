CPU: 13th Gen Intel(R) Core(TM) i5-13420H, 8 cores, 12 logical processors (JDK 25, Windows 11)

## Task 2: `synchronized`

`SynchronizedRunningTotals`: one `synchronized (this)` block in `add` and `synchronized` getters. `LostUpdateExperiment sync 20 8 50`: **0 wrong**, `RunningTotalsTest` passes (50 runs, 8 threads).

**Experiment 1, the wrong lock** (`synchronized (new Object())`): 20 of 20 runs wrong, lowest rows 2558 of 4500. `new Object()` creates a new lock on every call, so two threads never hold the same lock and nobody waits: it is the same as no lock. All accesses must use the *same* lock object. (Change undone.)

**Experiment 2, `volatile`** (`volatile` on `rows` and `revenue`, no lock): 20 of 20 runs wrong, lowest rows 2524 of 4500. `volatile` makes every single read and write visible to other threads, but `rows++` is still three steps (read, add, write) that can interleave, and `volatile` does not make the group atomic (slide 10). (Class and line deleted again.)

**Why is `t.revenue()` computed before the `synchronized` block?** It only reads the immutable row `t` and touches no shared field, so it needs no lock. Doing it outside keeps the critical section short, so other threads wait less.

## Task 3: atomics and `ConcurrentHashMap.merge`

`AtomicRunningTotals` uses `LongAdder` (rows), `AtomicReference.accumulateAndGet` (revenue) and `ConcurrentHashMap.merge` (categories); no `synchronized`.

**Step 2, still `getOrDefault` + `put`**: rows and revenue were right, but all 20 of 20 runs were wrong. One run's category map against the baseline:

```text
byCategory={Beverages=906.10, Electronics=15873.00, Grocery=6220.50, Household=2616.60, Personal Care=7032.70, Stationery=719.80}
expected  ={Beverages=1302.10, Electronics=26268.40, Grocery=9007.50, Household=3693.45, Personal Care=10052.60, Stationery=1041.05}
```

Every category total is too small. Each call (`getOrDefault`, `put`) is thread-safe alone, but between them another thread can read the same old value and write its sum; the second `put` overwrites the first (a check-then-act, slide 17). The map is not corrupted, the *two calls together* are not atomic. `merge` does read + add + write as one atomic call: with it, `atomic 20 8 50` gives **0 wrong**, and `RunningTotalsTest` has 2 passing tests.

### Timing (`TotalsTiming 2000`, 180,000 rows, 1 warm-up + 5 runs, median)

| impl | threads | median ms | all runs |
|---|---:|---:|---|
| sync | 1 | 12 | [11, 12, 12, 14, 22] |
| sync | 2 | 32 | [25, 30, 32, 35, 41] |
| sync | 4 | 31 | [28, 30, 31, 33, 38] |
| sync | 8 | 27 | [24, 26, 27, 27, 36] |
| atomic | 1 | 18 | [14, 16, 18, 20, 20] |
| atomic | 2 | 23 | [18, 18, 23, 24, 27] |
| atomic | 4 | 23 | [23, 23, 23, 24, 25] |
| atomic | 8 | 28 | [24, 27, 28, 28, 30] |

**Do more threads make these totals faster?** No: one thread is fastest for `sync` (12 ms vs 27 to 32 ms), and for `atomic` (18 ms vs 23 to 28 ms). Every row updates the same few variables, so there is *contention*: with the lock the threads wait for each other (and the lock hand-over costs time), with the atomics they keep retrying their compare-and-swap on the same memory location and bounce its cache line between cores. The work outside the shared update is tiny (the rows are already parsed), so there is nothing to run in parallel. The two variants are close; the numbers fluctuate from run to run (the machine was not idle), so I do not claim one is better.
