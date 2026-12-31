# Lab-06 Task 4: one worker process per branch

Data set: `data-lab04` (5,000 rows per branch per day).

## How it works (the crash drill)

```mermaid
flowchart LR
  P["<b>ProcessReportEngine</b><br/>parent JVM"]
  W1["WorkerMain PNH 2026-09<br/>crashed: exit 1"]
  W2["WorkerMain REP 2026-09<br/>child JVM, exit 0"]
  W3["WorkerMain BTB 2026-09<br/>child JVM, exit 0"]

  P -- "start()" --> W1
  P -- "start()" --> W2
  P -- "start()" --> W3
  W1 -. "no SUMMARY line, exit 1" .-> P
  W2 -. "SUMMARY line, exit 0" .-> P
  W3 -. "SUMMARY line, exit 0" .-> P

  style P fill:#d6e6ff,stroke:#1a6dff,color:#000
  style W1 fill:#fadadd,stroke:#d63344,color:#000
  style W2 fill:#d5ebdf,stroke:#198754,color:#000
  style W3 fill:#d5ebdf,stroke:#198754,color:#000
```

The SUMMARY line travels on stdout (a pipe). Log lines go to stderr, straight to the console.

## One worker by hand

```text
$ java -cp target/classes edu.itc.salesreport.ipc.WorkerMain PNH 2026-09 data-lab04
[worker 16484] PNH started
SUMMARY|branch=PNH|revenue=1242101.79|discounts=12513.51|receipts=50059|cat.Beverages=82554.96|cat.Electronics=509889.52|cat.Grocery=222595.48|cat.Household=140723.91|cat.Personal Care=242992.91|cat.Stationery=43345.01
[worker 16484] PNH done, 150000 rows
exit 0

$ java -cp target/classes edu.itc.salesreport.ipc.WorkerMain PNH
usage: WorkerMain BRANCH yyyy-MM dataDir
exit 2

$ java -cp target/classes edu.itc.salesreport.ipc.WorkerMain XYZ 2026-09 data-lab04
[worker 24996] XYZ started
[worker 24996] no files for XYZ
exit 3
```

## Parent with three workers

```text
parent pid 24592
PNH pid 16380 exit 0 revenue 1242101.79
REP pid 12956 exit 0 revenue 1242681.40
BTB pid 21128 exit 0 revenue 1247472.78
3 workers finished in 751 ms
```

The three revenues add up to 3732255.97, the chain revenue of the sequential engine.

## Crash drill (`WORKER_FAIL=PNH`)

```text
parent pid 24976
[worker 20256] PNH started
Exception in thread "main" java.lang.IllegalStateException: simulated crash in PNH
[worker 20448] REP started
[worker 11952] BTB started
[worker 20448] REP done, 150000 rows
[worker 11952] BTB done, 150000 rows
PNH pid 20256 FAILED: exit code 1
REP pid 20448 exit 0 revenue 1242681.40
BTB pid 11952 exit 0 revenue 1247472.78
3 workers finished in 614 ms
```

## Hang drill (`WORKER_HANG=REP`)

```text
parent pid 24452
PNH pid 14560 exit 0 revenue 1242101.79
REP pid 20760 FAILED: timeout after 10 s
BTB pid 13184 exit 0 revenue 1247472.78
3 workers finished in 10576 ms
```

`jcmd -l` after the drill showed no `WorkerMain` process left.

## Exit codes seen

| Code | Meaning | Seen in |
|---:|---|---|
| 0 | success | normal run |
| 1 | crash: uncaught exception | crash drill |
| 2 | wrong arguments | missing arguments |
| 3 | no data files for the branch | branch `XYZ` |

The hung worker was killed with `destroyForcibly()` after the timeout; the parent reports it as a timeout, not by its exit code.

## What a crash does

When PNH crashed, REP and BTB were not affected: they are separate processes, so both finished and returned their results. If the three branches had been threads in one JVM and one of them had called `System.exit(1)`, the whole JVM would have ended and the results of all three branches would have been lost.

## Changes to the lab starter

- The chain is named `ALL` and the branches are sorted by code, as in our `SequentialReportEngine`.
- The tests declare `throws IOException`, because our data generator throws it.
