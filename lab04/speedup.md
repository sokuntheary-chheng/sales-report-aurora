# Lab-04 Task 5: speed-up table

## Hardware and conditions

| | |
|---|---|
| CPU | 13th Gen Intel Core i5-13420H |
| Cores / logical CPUs | 8 / 12 |
| RAM | 15.6 GB |
| Operating system | Windows 11 Home Single Language |
| JDK | Java 25 (build 25+37-LTS-3491), Maven 3.9.11 |
| Running at the same time | the code editor (VS Code) and a browser, no other heavy program; power state not controlled |
| Data | September 2026, 5,000 rows per branch per day, seed 42: 90 files, 450,000 rows, 35 MB (`data-lab04/`, not committed; identical to the data of the starter kit) |

**Method:** for each engine 1 warm-up run, then the median of 5 runs; the JVM was warmed up with
3 sequential runs first; every report is checked with `equals` against the sequential report
after every run (the benchmark throws if one differs). The chain revenue of every engine is
3732255.97, the number of the brief. Command:
`java -Ddata=data-lab04 -cp target/classes edu.itc.salesreport.bench.SpeedupBenchmark`.

## Table (the last of two complete runs)

| Engine | Median (ms) | Speed-up |
|---|---:|---:|
| sequential | 393 | 1.0 |
| pool, 1 thread | 484 | 0.8 |
| pool, 2 threads | 245 | 1.6 |
| pool, 4 threads | 119 | 3.3 |
| pool, 8 threads | 98 | 4.0 |
| pool, 12 threads (= cores) | 100 | 3.9 |
| virtual threads | 97 | 4.1 |
| producer-consumer, 4 consumers (capacity 8) | 113 | 3.5 |
| fork/join (challenge) | 101 | 3.9 |
| CompletableFuture, 12 threads (challenge) | 129 | 3.0 |

**Noise.** The same benchmark was run twice on this data; the medians of the first run:

| Run | sequential | pool 1 | pool 2 | pool 4 | pool 8 | pool 12 | virtual | prod-cons | fork/join | CF |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| first run | 523 | 458 | 202 | 132 | 106 | 116 | 104 | 107 | 116 | 142 |

The sequential baseline moved between 393 and 523 ms (the editor and the browser were open; the
laptop was not forced to a power plan), and "pool, 1 thread" was sometimes faster and sometimes
slower than sequential. So single speed-up numbers have an error of about +-15 %, and differences
of 10 to 20 ms between the fast engines are not significant. The rows of the table are the
run that was made last, not the best one.

```mermaid
xychart-beta
  title "PoolReportEngine speed-up"
  x-axis "threads" [1, 2, 4, 8]
  y-axis "speed-up" 0 --> 8
  bar [0.8, 1.6, 3.3, 4.0]
```

## Amdahl's law

S(4) = 3.3, so the serial part is s = (4 / S - 1) / 3 = (4 / 3.3 - 1) / 3 = (1.212 - 1) / 3 = 0.071 (about 7 %).

Prediction for 8 threads: S(8) = 1 / (s + (1 - s) / 8) = 1 / (0.071 + 0.929 / 8) = 1 / (0.071 + 0.116) = 1 / 0.187 = 5.3.
Measured: 4.0 (393 / 98). The prediction is optimistic (5.3 against 4.0, 33 % too high): the real
speed-up grows more slowly than the law says, because more than the serial part limits it
(see b). With the first run (S(4) = 4.0, so s is about 0) the law would predict 8, measured 4.9. In both
runs the measurement is below the prediction.

## Answers

**(a) Fastest engine.** Pool with 8 threads (98 ms), virtual threads (97 ms), fork/join (101 ms) and
pool with 12 threads (100 ms) are inside 4 ms of each other, much less than the run-to-run noise
(10 to 20 ms; the order of these four changed in every run). So there is no fastest engine on this
computer. The producer-consumer engine (113 ms) is a little slower, and CompletableFuture
(129 ms, and the slowest in two runs) the slowest of the parallel engines: its chain of
`thenCombine` merges one file at a time.

**(b) Why the speed-up stops growing.** Beyond 4 threads the gain is small (8 threads: 4.0, 12
threads: 3.9). The computer has 8 physical cores; the other 4 logical CPUs are hyper-threads that
share the cores. Also the serial part stays: listing the files, merging the 90 aggregators and
building the report in `main`, the start of the tasks; and the threads share memory bandwidth,
the disk cache and the garbage collector (every thread allocates strings and `BigDecimal`s).
Amdahl's law with s = 0.07 allows at most 1/s = 14, but in practice these shared resources set
the limit much earlier.

**(c) Engine for Lab-08.** I would keep `PoolReportEngine` with a thread count equal to the
number of cores: it is as fast as the best engines (the differences are inside the noise),
it is the simplest to read and test (one task per file, one `Future`, merge in one place), a bad
file ends the run with a clear exception whose cause is the `IOException`, and the thread count
is a parameter that Labs 05 to 08 can tune. Virtual threads give no gain for this CPU-bound work;
the producer-consumer engine is slightly slower and harder to get right (poison pills).
