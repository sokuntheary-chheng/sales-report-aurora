# Lab-04 Task 1: first threads (one thread per branch)

Data: the 450,000 rows of the brief (`data-lab04/`, run with `-Ddata=data-lab04`; identical to the
files of the lecturer's starter kit, SHA-256 of `PNH-2026-09-01.csv` = `34643482...4795`).
Every run printed `same report as the sequential engine: true` and chain revenue `3732255.97`.

## Three runs

| Run 1 | Run 2 | Run 3 |
|---|---|---|
| worker-PNH finished file 10 of 30 | worker-BTB finished file 10 of 30 | worker-REP finished file 10 of 30 |
| worker-BTB finished file 10 of 30 | worker-PNH finished file 10 of 30 | worker-PNH finished file 10 of 30 |
| worker-REP finished file 10 of 30 | worker-REP finished file 10 of 30 | worker-BTB finished file 10 of 30 |
| worker-PNH finished file 20 of 30 | worker-REP finished file 20 of 30 | worker-PNH finished file 20 of 30 |
| worker-BTB finished file 20 of 30 | worker-BTB finished file 20 of 30 | worker-REP finished file 20 of 30 |
| worker-REP finished file 20 of 30 | worker-PNH finished file 20 of 30 | worker-BTB finished file 20 of 30 |
| worker-BTB finished file 30 of 30 | worker-REP finished file 30 of 30 | worker-PNH finished file 30 of 30 |
| worker-PNH finished file 30 of 30 | worker-BTB finished file 30 of 30 | worker-REP finished file 30 of 30 |
| worker-REP finished file 30 of 30 | worker-PNH finished file 30 of 30 | worker-BTB finished file 30 of 30 |
| chain revenue 3732255.97 in 501 ms | chain revenue 3732255.97 in 596 ms | chain revenue 3732255.97 in 602 ms |

**Where the order differs.** The order of the three "10 of 30" lines is different in each run
(PNH-BTB-REP, BTB-PNH-REP, REP-PNH-BTB), and so is the order of the "20 of 30" and "30 of 30"
lines. The three workers run at the same time on different cores; the scheduler of the operating
system decides which one prints first. This is *interleaving*: the lines of the threads are mixed
in an order we do not control. Only the result (the report) is always the same, because every
thread writes only its own slot `results[slot]` and `main` merges after `join()`.

## Experiment A: `t.run()` instead of `t.start()`

```text
main finished file 10 of 30
main finished file 20 of 30
main finished file 30 of 30
... (the same three lines for the second and the third branch, all printed by "main")
chain revenue 3732255.97 in 1031 ms
same report as the sequential engine: true
```

The thread name is `main`: `run()` is an ordinary method call, so no new thread is created and the
three branches run one after the other in the main thread. The order is now always the same and
there is no parallelism (1031 ms, about twice the 500 to 600 ms with `start()`). Only `start()`
creates a thread that then calls `run()`. `start()` is back in the code.

## Experiment B: no `join()`

```text
Exception in thread "main" java.lang.NullPointerException: Cannot read field "branches" because "other" is null
	at edu.itc.salesreport.engine.MonthAggregator.merge(MonthAggregator.java:94)
	at edu.itc.salesreport.FirstThreads.main(FirstThreads.java:60)
```

Without `join()` the main thread does not wait: it reaches `total.merge(part)` while the workers
are still reading their files, so `results[0]` is still `null` and `merge` fails with a
`NullPointerException`. (The workers then finish their work, but nobody uses it.) `join()` is what
guarantees that the worker is finished and that its write to `results[slot]` is visible to `main`.
The `join()` loop is back in the code.
