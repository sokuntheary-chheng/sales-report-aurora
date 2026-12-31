# Lab-06 Task 2: waiting work, platform pool vs virtual threads

## Method

- `IoBenchmark <mode> data-lab04`: 90 day files, 5,000 rows per branch per day, 900 pages of 500 rows.
- `SlowStorage` makes every page read wait 20 ms.
- Each configuration runs in a fresh JVM: 1 warm-up run, then 5 measured runs; the median is reported.
- Latency is measured from the submission of the task.
- The whole set was run twice.
- Every run had the same revenue as the sequential engine.

## Hardware

Intel Core i5-13420H (8 cores, 12 logical CPUs), 15.6 GB RAM, Windows 11 Home Single Language (10.0.26300), JDK 25.

## Results

### Set 1

| Mode | Median (ms) | Pages/s | p50 (ms) | p95 (ms) | CPU % |
|---|---:|---:|---:|---:|---:|
| pool-4 | 4935 | 182 | 2476 | 4693 | 2.1 |
| pool-16 | 1280 | 703 | 645 | 1208 | 10.8 |
| pool-64 | 357 | 2521 | 181 | 342 | 41.1 |
| pool-256 | 139 | 6475 | 82 | 155 | 66.5 |
| virtual | 123 | 7317 | 74 | 182 | 70.2 |

### Set 2

| Mode | Median (ms) | Pages/s | p50 (ms) | p95 (ms) | CPU % |
|---|---:|---:|---:|---:|---:|
| pool-4 | 4988 | 180 | 2497 | 4728 | 2.2 |
| pool-16 | 1281 | 703 | 640 | 1212 | 9.8 |
| pool-64 | 371 | 2426 | 194 | 349 | 40.0 |
| pool-256 | 145 | 6207 | 89 | 193 | 75.7 |
| virtual | 114 | 7895 | 84 | 167 | 72.3 |

## Throughput (average of the two sets)

```mermaid
xychart-beta
  title "Waiting work: throughput (1,000 pages/s)"
  x-axis [pool-4, pool-16, pool-64, pool-256, virtual]
  y-axis "1,000 pages/s" 0 --> 8
  bar [0.18, 0.70, 2.47, 6.34, 7.61]
```

## Check of pool-4

900 pages / 4 threads = 225 pages per thread.

- Set 1: W = 4935 ms / 225 = 21.9 ms, so at most 4 / 0.0219 s = 182 pages/s.
- Set 2: W = 4988 ms / 225 = 22.2 ms, so at most 4 / 0.0222 s = 180 pages/s.

Both match the measured throughput. W is about 2 ms more than the 20 ms wait because the thread also parses and adds up 500 rows, and `Thread.sleep` does not wake up exactly on time.

## Questions

**Why is the CPU utilisation so low for pool-4?**

Each of the 4 threads spends about 20 of its 22 ms per page waiting, and a waiting thread uses no CPU. The other pages sit in the queue. So the 12 logical CPUs are idle almost all the time (about 2 % used).

**Why does virtual need far fewer platform threads than pool-256 to be faster?**

When a virtual thread waits, it leaves its carrier (a platform thread), and the carrier runs another virtual thread. A few carriers, about one per logical CPU, can therefore keep all 900 pages waiting at the same time. In `pool-256`, every waiting page holds a whole platform thread, so only 256 pages can wait at once.

On our machine `virtual` is only a little faster than `pool-256` (about 1.2 times on average), and in set 1 its p95 was higher. With so many pages waiting together, the run is limited by the CPU work of parsing (about 70 % CPU), not only by the waiting.
