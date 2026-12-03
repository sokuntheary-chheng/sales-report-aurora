| Class | Field | Guard | Why |
|-------|-------|-------|-----|
| SynchronizedRunningTotals | rows, revenue, byCategory | lock of `this` | all three change together in `add()`; the getters take the same lock |
| AtomicRunningTotals | rows | `LongAdder` (atomic) | a counter updated by every row; no other field depends on it |
| AtomicRunningTotals | revenue | `AtomicReference` + `accumulateAndGet` | one immutable `BigDecimal`, replaced by compare-and-swap |
| AtomicRunningTotals | byCategory | `ConcurrentHashMap.merge` | read + add + write must be one atomic call (`getOrDefault` + `put` lost updates) |
| UnsafeRunningTotals | rows, revenue, byCategory | none (broken on purpose) | only used to show the lost update |
| SharedBranchTotals | acc (the `MonthAggregator` of one branch) | lock of `this` | `MonthAggregator` is not thread-safe; `add` and `copy` both hold the lock |
| SharedTotalsReportEngine | branches (map) | `ConcurrentHashMap` + `computeIfAbsent` | each branch object is created exactly once, even if two tasks start together |
| SharedTotalsReportEngine | rejected (invalid-row messages) | `ConcurrentLinkedQueue` | many tasks append, the main thread reads after the latch |
| SharedTotalsReportEngine | open | `AtomicInteger` | files open right now, changed by many tasks |
| SharedTotalsReportEngine | peakOpen | `AtomicInteger` (`accumulateAndGet(max)`) | highest value of `open`; atomic max |
| SharedTotalsReportEngine | openFiles | `Semaphore` (itself thread-safe) | limits the files read at the same time to 4 |
| SharedTotalsReportEngine | done (`CountDownLatch`) | the latch (itself thread-safe) | `countDown()` in `finally`; `await(60 s)` in the main thread |
| BranchLedger | revenue | lock of `this` | `add` and `revenue()` are synchronized; `moveBroken`/`move` also lock the ledger from outside to hold two ledgers together |
| BoundedBuffer | items | lock of `this` (`synchronized` + `wait`/`notifyAll`) | one deque shared by producers and consumers |
| ConditionBuffer | items | `ReentrantLock lock` (+ `notFull`, `notEmpty` conditions) | same deque; two wait sets, one per condition |
