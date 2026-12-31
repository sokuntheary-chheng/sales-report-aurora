# Lab-06 · Concept of Multitasking

| File | Task | Content |
|------|------|---------|
| observations.md | 1 | processes and threads, answers |
| thread-dump.txt | 1 | `jcmd Thread.print`, pool mode |
| io-results.md | 2 | waiting work: tables, chart, answers |
| cpu-results.md | 3 | computing work: pool sizes, chart, choice |
| process-run.md | 4 | worker processes, crash and hang drills, exit codes |
| comparison.md | 5 | four models in one table |
| adr-006-multitasking-model.md | 5 | the recommendation |
| backpressure.md | Challenge | Flow back-pressure: bounded against unbounded |

## Inputs reused

| Input | From | Commit or tag |
|-------|------|---------------|
| ReportEngine, SequentialReportEngine, PoolReportEngine, DataFiles, model records, parser, SalesDataGenerator | Lab-04 | `6e89a45` |
| BranchTotals, ReportAssembler | Lab-06 | kit A |
| ExecutorReportEngine, CpuMeter, Stats, SlowStorage, ReportCheck, EnginesMatchSequentialTest | Lab-06 | kit B |

## Changes to the kits and starters

- `DataFiles` got `files`, `dataRows` and `totalsOf`; `SalesDataGenerator.BRANCHES` is now public.
- The chain is named `ALL` and branches are sorted by code, as in our `SequentialReportEngine`.
- `CpuBenchmark` and `ModelComparison` add up rows with the same code in every model.
- The tests declare `throws IOException`.

## Change log

| Date | Author(s) | Change |
|------|-----------|--------|
| 2026-12-31 | Sokuntheary Chheng | ObserveRun, IoBenchmark, CpuBenchmark, WorkerMain, ProcessReportEngine, ModelComparison, ADR-006, FlowIngestion and its test |
