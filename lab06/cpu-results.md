# Lab-06 Task 3: computing work, how big should the pool be?

## Method

- `CpuBenchmark data-big`: 90 day files, 20,000 rows per branch per day.
- For each engine: 1 warm-up run, then 5 measured runs; the median is reported.
- Every report is checked against the sequential engine with `ReportCheck.requireSameTotals`.
- The pool sizes and virtual threads all use `ExecutorReportEngine`, so only the executor differs.
- The whole set was run twice. Speed-up is relative to `pool-1` of the same set.
- Default JVM settings.

## Hardware

Intel Core i5-13420H (8 cores: 4 performance and 4 efficiency; 12 logical CPUs), 15.6 GB RAM, Windows 11 Home Single Language (10.0.26300), JDK 25.

## Results

### Set 1

| Engine | Median (ms) | Speed-up | CPU % |
|---|---:|---:|---:|
| pool-1 | 1312 | 1.00x | 12.3 |
| pool-2 | 705 | 1.86x | 23.3 |
| pool-4 | 509 | 2.58x | 42.6 |
| pool-8 | 524 | 2.50x | 69.2 |
| pool-12 | 495 | 2.65x | 81.0 |
| pool-24 | 504 | 2.60x | 81.2 |
| pool-96 | 511 | 2.57x | 81.4 |
| virtual | 505 | 2.60x | 82.2 |

### Set 2

| Engine | Median (ms) | Speed-up | CPU % |
|---|---:|---:|---:|
| pool-1 | 1299 | 1.00x | 13.0 |
| pool-2 | 817 | 1.59x | 24.9 |
| pool-4 | 585 | 2.22x | 40.8 |
| pool-8 | 506 | 2.57x | 67.5 |
| pool-12 | 516 | 2.52x | 80.9 |
| pool-24 | 510 | 2.55x | 78.7 |
| pool-96 | 541 | 2.40x | 76.7 |
| virtual | 508 | 2.56x | 79.2 |

## Speed-up (average of the two sets)

Bars: measured. Line: ideal, flat at the 8 physical cores.

```mermaid
xychart-beta
  title "Computing work: speed-up over pool-1"
  x-axis [pool-1, pool-2, pool-4, pool-8, pool-12, pool-24, pool-96, virtual]
  y-axis "speed-up" 0 --> 9
  bar [1.00, 1.73, 2.40, 2.54, 2.59, 2.58, 2.49, 2.58]
  line [1, 2, 4, 8, 8, 8, 8, 8]
```

## Questions

**(a) From which pool size does the speed-up stop growing?**

From about 8 threads. The average speed-up is 2.40x with 4 threads and 2.54x with 8. Larger pools stay between 2.49x and 2.59x, and these differences are noise.

**(b) Why is it far below the ideal, even though the CPU is busy?**

- The garbage collector uses CPU too. The report creates many `String` and `BigDecimal` objects, and even `pool-1` uses 12 to 13 % of 12 logical CPUs, which is about 1.5 CPUs.
- All threads share the same memory, so they compete for memory bandwidth and allocation.
- Part of the run is not parallel: the main thread merges the results of the 90 files one by one. By Amdahl's law, this serial part limits the speed-up.
- Only 4 of the 8 cores are performance cores, and 12 logical CPUs are not 12 full cores, so the ideal line is optimistic for this CPU.

A busy CPU does not mean useful speed: from 8 to 12 threads, CPU use rises from about 68 % to 81 % but the run does not get clearly faster.

**(c) Do virtual threads help here?**

No. `virtual` reaches 2.58x, the same as `pool-12` (2.59x). The tasks compute and hardly wait. Virtual threads run on about one carrier per logical CPU, so they add no computing power.

## Choice

For computing work on our machine we choose a pool of **8 threads**, because it reaches 2.54x, within 2 % of the best result (2.59x with 12 threads), while using less CPU (about 68 % instead of 81 %).
