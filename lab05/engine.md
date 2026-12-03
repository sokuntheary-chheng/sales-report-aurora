CPU: 13th Gen Intel(R) Core(TM) i5-13420H, 8 cores, 12 logical processors (JDK 25, Windows 11)

## The test can fail

With `synchronized` removed from `SharedBranchTotals.add`, `mvn test` gives (shortened):

```text
[ERROR] Tests run: 2, Failures: 1, Errors: 0, Skipped: 0 -- in SharedTotalsReportEngineTest
[ERROR] SharedTotalsReportEngineTest.fiftyRunsEqualTheSequentialReport:40 branches, run 1 ==> expected: <[BranchSummary[branch=BTB, revenue=102699.25, discounts=359.20, receipts=3000, revenueByCategory={Beverages=2558.20, Electronics=51635.50, Grocery=18671.90, ...
```

(`synchronized` was put back; test with it: 2 tests, 0 failures, the 50 runs take about 3 s.)

## Timing (`EngineTiming 2000 8`, 180,000 rows, 8 threads, 1 warm-up + 5 runs, median)

```text
rows=180000 threads=8 cores=12
SequentialReportEngine     median  409 ms  runs [383, 395, 409, 415, 492]  same=true
PoolReportEngine           median  142 ms  runs [133, 139, 142, 190, 214]  same=true
SharedTotalsReportEngine   median  193 ms  runs [177, 180, 193, 205, 234]  same=true
peak open files (SharedTotalsReportEngine): 4
```

`same=true` compares the whole report with the sequential one. Peak open files is 4, as the `Semaphore(4)` allows.

## Why is PoolReportEngine faster than SharedTotalsReportEngine?

`PoolReportEngine` shares nothing: each task fills its own `MonthAggregator` without any lock and the results are merged once at the end, so the threads never wait for each other. In `SharedTotalsReportEngine` all 30 tasks of a branch add every row to one object behind one lock, so the threads queue up for the lock (contention, as in Task 3), and the semaphore also lets only 4 files be read at once. The shared version was still faster than sequential (193 vs 409 ms) because file reading and parsing happen outside the lock. I would still choose a shared, locked total when the result is needed *while* the work runs (a live counter or a progress/dashboard view), when the partial results are too big to keep one per task, or when the update is rare compared with the work around it, because then the lock is hardly ever contended.
