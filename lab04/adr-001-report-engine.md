# ADR-001: Which report engine for Lab-08

Status: accepted (2026-11-29)

## Context

Lab-08 will run the report on about 1 million rows (this lab: 450,000 rows in 90 files, chain revenue 3732255.97). The
report must be exactly the one of `SequentialReportEngine`. The computer: Intel Core i5-13420H,
8 cores / 12 logical CPUs, 15.6 GB RAM, Windows 11, JDK 25. The work per file is mostly
computing (parsing, adding up `BigDecimal`s) after a short read, so it is CPU-bound.

## Options measured (1 warm-up, median of 5, every report checked; see `speedup.md`)

| Engine | Median (ms) | Speed-up |
|---|---:|---:|
| sequential | 393 | 1.0 |
| pool, 8 threads | 98 | 4.0 |
| pool, 12 threads | 100 | 3.9 |
| virtual threads | 97 | 4.1 |
| producer-consumer, 4 consumers | 113 | 3.5 |
| fork/join | 101 | 3.9 |
| CompletableFuture, 12 threads | 129 | 3.0 |

The run-to-run noise is 10 to 20 ms (the sequential baseline moved between 393 and 523 ms in two
runs), so pool, virtual threads and fork/join are not distinguishable; producer-consumer is a
little slower and CompletableFuture the slowest.

## Decision

Use `PoolReportEngine` with `Runtime.getRuntime().availableProcessors()` threads for Lab-08.

## Consequences

- **Speed:** about 4 times faster than the sequential engine on this computer (run-to-run noise
  +-15 %), the same as the best alternatives; no engine is significantly faster, so speed does not decide.
- **Readability and tests:** the pool engine is the shortest to read: submit one task per file,
  `get()` the results, merge in one thread. Fork/join needs a recursive task and a threshold; the
  CompletableFuture chain (`thenCombine`) hides the merge order and needs the wrapping of the
  `IOException` in a `Supplier`; producer-consumer needs a queue and poison pills, and a lost pill
  hangs the run. All are covered by equality tests with the sequential engine.
- **Bad file:** the pool engine ends with an `IllegalStateException` whose cause is the
  `IOException` (tested). Fork/join and CompletableFuture also fail with the `IOException`
  somewhere in the cause chain (tested; a deeper chain, because of `UncheckedIOException` and
  `CompletionException`). The pool is closed by `try (...)` in every case.
- **Risks:** one result per file means 90 (later more) aggregators in memory before merging; if
  Lab-08 has many more files, merge in batches. If the tasks start to wait for I/O or for a
  network, measure virtual threads again: they then win (see `virtual-threads.md`).
- JMH was not used; the simple method (warm-up and median) is enough to separate the groups.
