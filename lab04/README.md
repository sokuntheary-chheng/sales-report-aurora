# Lab-04 · Multithreaded design structures

Branch `lab-04`. The work was done alone (one author, `sokuntheary-chheng`), so the rule
"each partner authors two classes" cannot be shown in the Git history.

## Files of this lab

| Path | Task | Author |
|---|---|---|
| `src/main/java/edu/itc/salesreport/engine/` `ReportEngine`, `FileContent`, `DataFiles`, `MonthAggregator`, `SequentialReportEngine` | Setup (starter kit, written here: see notes) | sokuntheary-chheng |
| `src/main/java/edu/itc/salesreport/ReportMain.java` | Setup | sokuntheary-chheng |
| `src/main/java/edu/itc/salesreport/ingest/SalesDataGenerator.java` (public constructor and `generate(...)`, 11 lines added) | Setup | sokuntheary-chheng |
| `src/test/java/edu/itc/salesreport/engine/SequentialReportEngineTest.java` | Setup | sokuntheary-chheng |
| `.gitignore` (added `data-lab04/` and `SalesReport/`) | Setup | sokuntheary-chheng |
| `src/main/java/edu/itc/salesreport/FirstThreads.java`, `lab04/first-threads.md` | 1 | sokuntheary-chheng |
| `engine/PoolReportEngine.java`, `src/test/.../engine/EngineEqualityTest.java` | 2 | sokuntheary-chheng |
| `engine/VirtualThreadReportEngine.java`, `bench/SleepExperiment.java`, `lab04/virtual-threads.md` | 3 | sokuntheary-chheng |
| `engine/ProducerConsumerReportEngine.java`, `lab04/producer-consumer.md` | 4 | sokuntheary-chheng |
| `bench/SpeedupBenchmark.java`, `lab04/speedup.md`, `lab04/README.md` | 5 | sokuntheary-chheng |
| `engine/ForkJoinReportEngine.java`, `engine/CompletableFutureReportEngine.java`, `ChallengeEnginesTest.java`, `lab04/adr-001-report-engine.md` | Challenge | sokuntheary-chheng |

## Inputs reused from earlier labs

| Input | From | Note |
|---|---|---|
| Records in `model/` (`SaleTransaction`, `BranchSummary`, `MonthlyReport`, ...) | Labs 02 and 03, start of branch `lab-04` (commit 39175c3) | used unchanged |
| `ingest/CsvTransactionParser` | Lab-02, commit 39175c3 | used unchanged by `DataFiles` |
| `ingest/SalesDataGenerator`, measurement mode | Lab-03, commit 39175c3 | `month rows seed dir` writes the 450,000 rows |
| `pom.xml` | Labs 02 and 03 | unchanged (already Java 25, JUnit 6.1.3) |
| MVVM viewer `ui/` | Lab-03 | not used, unchanged |

## Notes (differences from the brief)

- The starter-kit sections of the brief had no code (they were empty), so the `engine` kit
  (`ReportEngine`, `FileContent`, `DataFiles`, `MonthAggregator`, `SequentialReportEngine`,
  `ReportMain`) was written for this lab on top of the existing model and parser. It was then
  checked against the lecturer's starter kit (folder `SalesReport/`): on the same data both give
  exactly the numbers of the brief: chain revenue **3732255.97**, discounts 37977.03, 149,912
  receipts, anomalies 0.
- The benchmark data (`data-lab04/`, ignored) were generated with the lecturer's
  `SalesDataGenerator` (`2026-09 5000 42`): 90 files, 450,000 rows, and the SHA-256 of
  `PNH-2026-09-01.csv` is `34643482e5342157df01971119d09030d40ca53e5f0381839f7ff43a97b44795`, as in the
  brief. The folder is `data-lab04/`, not `data/`, so the data of Labs 02 and 03 are not
  overwritten. The tools read the folder from `-Ddata=<folder>`.
- The folder `SalesReport/` (the lecturer's kit, with its own `pom.xml`, `data/` and `target/`) is
  only a reference copy, is ignored by Git and is not part of the submission.
- Experiments A and B of Task 1 ran on temporary copies of `FirstThreads` outside the project;
  the one-pill experiment of Task 4 edited the engine temporarily and it was restored.

## Results

`mvn verify` passes (engine tests: 4 `SequentialReportEngineTest`, 11 `EngineEqualityTest`,
4 `ChallengeEnginesTest`). Best speed-up: about 4 times (8 to 12 threads, noise +-15 %); see `speedup.md`.

## Change log

| Date | What changed | Who |
|---|---|---|
| 2026-11-29 | Lab-04: sequential kit, one thread per branch, pool, virtual-thread and producer-consumer engines, benchmarks, challenge engines and ADR | sokuntheary-chheng |
