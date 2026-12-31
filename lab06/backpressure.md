# Lab-06 challenge: back-pressure with Flow

## Method

- Data set `data-lab04`: 450,000 rows. The parser "saves" each batch with `Thread.sleep(1)`.
- All runs gave the same revenue as the sequential engine: 3732255.97.
- Flow against unbounded: each configuration ran twice, each time in a fresh JVM (no warm-up).
- Batch and buffer experiments: 1 warm-up run, then 5 measured runs; the median is reported.
- Intel Core i5-13420H (8 cores, 12 logical CPUs), 15.6 GB RAM, Windows 11, JDK 25.

## Flow against unbounded (batch 256, buffer 256)

| Mode | Heap limit | Max buffered rows | Wall time (ms) | Peak heap (MB) |
|---|---|---:|---:|---:|
| flow | default | 288 / 288 | 4398 / 4399 | 162 / 161 |
| unbounded | default | 307,408 / 325,072 | 4517 / 4530 | 300 / 319 |
| flow | `-Xmx48m` | 288 / 288 | 4484 / 4611 | 46 / 46 |
| unbounded | `-Xmx48m` | - | `OutOfMemoryError` (both runs) | - |

With Flow the reader waits when the buffer is full, so memory stays small and the program survives with a 48 MB heap. Without back-pressure most of the rows wait in the queue and the program dies. The wall time is about the same, because the slow parser sets the pace in both.

## Batch and buffer size (Flow)

| Buffer | Batch | Median (ms) | Max buffered rows |
|---:|---:|---:|---:|
| 256 | 16 | 63,646 | 272 |
| 256 | 256 | 4,290 | 288 |
| 256 | 1024 | 1,711 | 288 |
| 16 | 256 | 4,734 | 18 |
| 1024 | 256 | 4,311 | 1,152 |

- **Batch size decides the speed.** The parser sleeps once per batch: about 28,000 times with batch 16, 1,758 times with 256 and 440 times with 1024. On Windows a 1 ms sleep can last longer than 1 ms.
- **Buffer size decides the memory.** It limits how many rows can wait. A larger buffer than 256 did not make the run faster.

## Why is dropping rows wrong for a sales report?

Every row is a real sale. If rows were dropped when the buffer is full, revenue, discounts and receipts would be too low, and the amount missing would change from run to run with the speed of the machine. The report would not match the sequential engine or the money in the tills, and nobody could tell which sales are missing. It is better to make the reader wait: the report may take longer, but it is complete.
