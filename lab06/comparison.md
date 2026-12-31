# Lab-06 Task 5: four multitasking models

## Method

- `ModelComparison data-big`: 90 day files, 20,000 rows per branch per day.
- For each model: 1 warm-up run, then 5 measured runs; the median is reported.
- Every report is checked against `SequentialReportEngine` with `ReportCheck.requireSameTotals`.
- All four models add up the rows with the same code (`BranchTotals`), so only the multitasking model differs.
- The whole set was run twice. Speed-up is relative to `sequential` of the same set.

## Hardware

Intel Core i5-13420H (8 cores, 12 logical CPUs), 15.6 GB RAM, Windows 11 Home Single Language (10.0.26300), JDK 25.

## Results

### Set 1

| Model | Median (ms) | Speed-up | CPU % | Peak threads |
|---|---:|---:|---:|---:|
| sequential | 1376 | 1.00x | 10.7 | 7 |
| pool-12 | 540 | 2.55x | 79.3 | 19 |
| virtual | 527 | 2.61x | 79.2 | 20 |
| process | 1242 | 1.11x | 0.1 | 20 |

### Set 2

| Model | Median (ms) | Speed-up | CPU % | Peak threads |
|---|---:|---:|---:|---:|
| sequential | 1336 | 1.00x | 10.5 | 7 |
| pool-12 | 499 | 2.68x | 81.4 | 19 |
| virtual | 510 | 2.62x | 81.4 | 20 |
| process | 1291 | 1.03x | 0.1 | 20 |

## Crash in one branch

| Model | What happens |
|---|---|
| sequential | An exception stops the run: no report. `System.exit` or a native crash ends the JVM. |
| pool | The exception comes out of `Future.get()`, so the report fails, but the JVM survives. `System.exit` or a native crash ends the JVM with all branches. |
| virtual | The same as the pool: virtual threads live in the same JVM. |
| process | Only that worker ends (exit code 1). The other two finish and `runWorkers` returns their results (see `process-run.md`). `generate` still refuses to build an incomplete report. |

## Two surprising numbers

**Why does `process` show almost 0 % CPU?**
`CpuMeter` measures the CPU time of its own JVM only. In the `process` model the work happens in three child JVMs, which it does not see. The parent only waits and reads three lines.

**Why is `process` slower than the pool?**
Each worker adds up its 30 files with one thread, so at most 3 threads do the work, not 12. Each run also starts three new JVMs, which must load classes and compile the code again: they are always cold, while the pool runs in a warmed-up JVM.
