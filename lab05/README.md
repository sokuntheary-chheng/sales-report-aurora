# Lab-05 · Threads communication and synchronization

Branch `lab-05`. Done alone (one author, `sokuntheary-chheng`), so the pair roles of the brief cannot be shown in the Git history.
Hardware: 13th Gen Intel(R) Core(TM) i5-13420H, 8 cores / 12 logical processors, JDK 25, Maven 3.9.11.

## Files of this lab

| Path | Task | Purpose |
|---|---|---|
| `engine/RunningTotals`, `UnsafeRunningTotals`, `LostUpdateExperiment` | 1 | the totals interface, the broken version, the experiment runner |
| `engine/SynchronizedRunningTotals` | 2 | fix with one lock |
| `engine/AtomicRunningTotals`, `TotalsTiming` | 3 | fix with `LongAdder`, `AtomicReference`, `ConcurrentHashMap.merge`; timing |
| `test/.../RunningTotalsTest` | 2, 3 | 50 runs x 8 threads, 0 wrong, for `sync` and `atomic` |
| `engine/SharedBranchTotals`, `SharedTotalsReportEngine` | 4 | Lab-05 output: shared locked totals per branch, `CountDownLatch`, `Semaphore(4)` |
| `engine/EngineTiming` | 4 | median timing of the three engines, peak open files |
| `test/.../SharedTotalsReportEngineTest` | 4 | stress test: 50 runs equal to `SequentialReportEngine`, peak open files <= 4 |
| `engine/BranchLedger`, `RevenueCorrections`, `DeadlockDemo` | 5 | cause the deadlock, fix with a global lock order |
| `test/.../RevenueCorrectionsTest` | 5 | opposite moves finish (10 s limit) and keep the sum |
| `lab05/lost-update.md`, `fixes.md`, `engine.md`, `deadlock-dump.txt`, `deadlock.md`, `guarded-by.md` | 1 to 5 | written answers, tables, jcmd dump |
| `engine/BlockingBuffer`, `BoundedBuffer`, `ConditionBuffer` | Challenge | own blocking queues (`wait`/`notifyAll`, and lock + two conditions) |
| `engine/ProducerConsumerReportEngine` (changed) | Challenge | now uses `BoundedBuffer` instead of `ArrayBlockingQueue` |
| `test/.../BufferTestSupport`, `BoundedBufferTest`, `ConditionBufferTest`, `ProducerConsumerBoundedBufferTest` | Challenge | 4 producers + 4 consumers x 10; engine equals sequential |
| `test/.../QueueBenchmark`, `pom.xml` (JMH deps, `-proc:full`) | Challenge | JMH speed comparison of the three queues |
| `lab05/challenge.md` | Challenge | the three "why" answers and the speed table |
| `.gitignore` | Setup | `SalesReport/` changed to `/SalesReport/` (see notes) |

## Inputs reused from earlier labs

| Input | From | Note |
|---|---|---|
| `model/`, `ingest/CsvTransactionParser`, `ingest/SalesDataGenerator` (`generate(...)`) | Labs 02 to 04, tag/branch `lab-04` | unchanged |
| `ReportEngine`, `SequentialReportEngine`, `PoolReportEngine`, `DataFiles`, `FileContent`, `MonthAggregator`, `ProducerConsumerReportEngine` | Lab-04 (branch `lab-04` work) | used as is; only `ProducerConsumerReportEngine` changed (challenge) |
| Timing method (1 warm-up, 5 runs, median) | Lab-04 | used in `TotalsTiming`, `EngineTiming` |
| Brief's fallback kit (`BranchAccumulator`, `MonthFiles`, `ReportAssembler`) | not used | the repo already has `MonthAggregator` and `DataFiles`; `SharedBranchTotals` wraps `MonthAggregator` and the report is built with `MonthAggregator.toReport`. `ReportAssembler` is not needed. |

## Notes (differences from the brief)

- The generator of this repo gives different numbers than the lecturer's one: with 50 rows per file the chain has 4,500 rows and revenue 51365.10 (the brief: 47043.42), and it writes no invalid rows. All tables use the actual numbers. `SharedTotalsReportEngineTest` appends one invalid row to a file so the anomalies are compared too.
- `.gitignore` had `SalesReport/` (the lecturer's kit folder). Without a leading `/` it also matches the package folder `src/.../salesreport/` on Windows, so every new source file there was ignored by Git. It is now `/SalesReport/`. Because of this, the Lab-04 engine classes (`engine/DataFiles`, `PoolReportEngine`, ..., `bench/`, `FirstThreads`, `ReportMain`) were never committed on `main`/`lab-04`; they show as untracked and must be added together with this lab so the project compiles from a fresh clone.
- JMH comparison of the queues: done (`QueueBenchmark`, result table in `challenge.md`). It needed `jmh-core` and `jmh-generator-annprocess` 1.37 (test scope) in `pom.xml` and `-proc:full` in the compiler plugin.

## Results

`mvn verify`: 112 tests, 0 failures. `LostUpdateExperiment unsafe 20 8 50`: 20 wrong; `sync 20 8 50` and `atomic 20 8 50`: 0 wrong. `SharedTotalsReportEngine` median 193 ms (sequential 409 ms, pool 142 ms), peak open files 4.

## Change log

| Date | Who | What |
|---|---|---|
| 2026-12-03 | sokuntheary-chheng | Lab-05: lost-update experiment, synchronized and atomic totals, `SharedTotalsReportEngine` with latch and semaphore, deadlock demo and fix, guards table, challenge buffers |
