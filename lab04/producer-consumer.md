# Lab-04 Task 4: producer-consumer

`ProducerConsumerReportEngine`: the calling thread reads the files and puts them into an
`ArrayBlockingQueue`; N consumers take them and parse them into their own `MonthAggregator`;
one poison pill per consumer ends the run. `mvn test` passes: 11 tests in `EngineEqualityTest`
(1, 2, 4 and 8 consumers with capacity 2, plus the bad file).

## Experiment: only one pill

In the `finally` block the loop `for (int i = 0; i < consumers; i++)` was changed to
`i < 1`, so only one pill was put. Result of `mvn test -Dtest=EngineEqualityTest`:

```text
[ERROR] Tests run: 11, Failures: 0, Errors: 4, Skipped: 0, Time elapsed: 86.67 s <<< FAILURE!
[ERROR]   EngineEqualityTest.producerConsumerEqualsSequential(int)[2] » Timeout ... timed out after 20 seconds
[ERROR]   EngineEqualityTest.producerConsumerEqualsSequential(int)[3] » Timeout ... timed out after 20 seconds
[ERROR]   EngineEqualityTest.producerConsumerEqualsSequential(int)[4] » Timeout ... timed out after 20 seconds
[ERROR]   EngineEqualityTest.producerConsumerFailsOnABadFileInsteadOfHanging » Timeout ... timed out after 20 seconds
```

Four tests failed, each after 20 s (the `@Timeout`); the test with 1 consumer still passed,
because one pill is enough for one consumer. With N >= 2 consumers, one consumer takes the
pill and ends, the other N-1 stay blocked in `queue.take()` for ever, `future.get()` never
returns and the pool cannot close: the run hangs. The bad-file test hangs in the same way
(it uses 4 consumers). The correct code (one pill per consumer) is back and all tests pass again.

## Why `finally`, and what the capacity protects against

The pills are put in `finally` so that they are put also when `DataFiles.read` throws an
`IOException` (a bad file): without them the consumers would wait for ever in `take()`, the
pool would never close and the exception would never reach the caller; with them the consumers
end, and the `IOException` leaves `generate` as the cause of the exception. The bounded capacity
protects the memory: the producer is I/O work and is usually faster than the consumers, so with an
unbounded queue it could read all the files into memory (35 MB here, but gigabytes in
production) before the consumers have parsed them. With a bounded queue `put()` waits when the
queue is full, so the producer is slowed down to the speed of the consumers (back-pressure).
