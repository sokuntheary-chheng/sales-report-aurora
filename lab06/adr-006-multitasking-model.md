# ADR-006: Multitasking model for the monthly report system

- Status: proposed
- Date: 2026-12-31
- Deciders: Sokuntheary Chheng
- Reviewed by: not reviewed (I worked alone)

## Context

The report reads 90 day files (about 1.8 million rows in `data-big`) for the branches PNH, REP and BTB.
Hardware: Intel Core i5-13420H (8 cores, 12 logical CPUs), 15.6 GB RAM, Windows 11, JDK 25.
Rules: totals must equal the sequential engine; the PDF library is native code and crashed twice last month.

## Decision

| Part of the work | Model | Evidence (file: number) |
|---|---|---|
| Download day files from branches | One virtual thread per page, with a limit on open requests | `io-results.md`: virtual 7317 and 7895 pages/s, pool-4 182 and 180 pages/s |
| Parse and add up the rows | Platform pool of 8 threads | `cpu-results.md`: pool-8 2.54x, pool-12 2.59x, virtual 2.58x (averages) |
| Render the PDF (native library) | Separate renderer process with a timeout | `process-run.md`: the crashed worker ended with exit 1 and the other two finished |
| Report viewer UI (Lab-03) | Keep the UI thread free; run the report on a background thread | `comparison.md`: a report takes about 500 ms with a pool and 1336 to 1376 ms sequentially |
| Run an analyst's Python script | Separate process (`ProcessBuilder`), killed after a timeout | `process-run.md`: the hung worker was killed after 10 s and the others finished |

## Design

```mermaid
flowchart LR
  D["Download day files<br/>virtual threads"] --> P["Parse and add up<br/>platform pool of 8"]
  P --> C["Report JVM"]
  C --> R["Renderer process<br/>native PDF library"]
  C --> S["Python process<br/>analyst script"]
```

## Consequences

Good:
- Waiting work and computing work each use the model that measured well for them.
- A crash or hang in the PDF library or in a script cannot take the report JVM down.

Bad (the price we accept):
- Starting a process costs time: in `comparison.md` the `process` model took 1242 to 1291 ms, against 499 to 540 ms for the pool.
- Data between processes must be turned into messages and parsed, and exit codes and timeouts must be handled.
- The cost of a renderer process has not been measured with a real PDF library, so that decision is provisional.

## Alternatives we rejected

1. One worker process per branch for parsing, because it was much slower: 1.11x and 1.03x, against 2.55x and 2.68x for the pool (`comparison.md`).
2. Virtual threads for parsing, because computing work does not wait, so they add nothing: 2.58x against 2.59x for pool-12 (`cpu-results.md`).
3. A very large platform pool, because 96 threads (2.49x) were no faster than 8 (2.54x) (`cpu-results.md`).
