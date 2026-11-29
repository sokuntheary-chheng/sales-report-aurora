# Lab-04 Task 3: virtual threads

## Hardware

13th Gen Intel Core i5-13420H, 8 cores, 12 logical CPUs, 15.6 GB RAM, Windows 11 Home,
Java 25 (build 25+37-LTS-3491), Maven 3.9.11. Other programs (browser, editor) were open.

## Sleep experiment (2,000 tasks of 100 ms, 1 warm-up run, median of 5 runs)

| Executor | Measured median | Computed by hand (tasks / threads x 0.1 s) |
|---|---:|---|
| platform pool, 100 threads | 2025 ms | 2000 / 100 x 0.1 s = 2.0 s |
| platform pool, 500 threads | 456 ms | 2000 / 500 x 0.1 s = 0.4 s |
| virtual thread per task | 120 ms | all 2000 wait together = 0.1 s |

The measurements are a little above the hand calculation (starting threads, scheduling).

## Explanation

These tasks only wait (I/O-bound): a platform thread that sleeps still holds an operating-system
thread, so a pool of 100 threads can wait for only 100 tasks at the same time and needs 20 rounds.
A virtual thread that waits is unmounted from its carrier thread, so the few carrier threads are
free to run other virtual threads, and all 2,000 tasks wait together, which costs about one
waiting time (0.1 s). `ReportMain` and the report engines mostly compute (CPU-bound): parsing and
adding up rows keeps a core busy, a virtual thread never waits, and the number of carrier threads
equals the number of cores, so there is nothing to gain over a pool of the same size. This is
visible in the speed-up table: virtual threads (97 ms) and the pool with 8 or 12 threads
(98 / 100 ms) are equal within the noise.
