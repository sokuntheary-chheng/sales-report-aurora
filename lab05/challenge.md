# Challenge: our own blocking queue

CPU: 13th Gen Intel(R) Core(TM) i5-13420H, 8 cores, 12 logical processors (JDK 25, Windows 11)

## Done

- `BoundedBuffer<T>` (`synchronized`, `wait`/`notifyAll`) and `ConditionBuffer<T>` (`ReentrantLock` + `notFull` / `notEmpty`). Both implement a small interface `BlockingBuffer<T>` (`put`, `take`).
- `BoundedBufferTest` and `ConditionBufferTest` (4 producers, 4 consumers, 100,000 items, repeated 10 times, 20 s timeout): 10 of 10 pass for each.
- `ProducerConsumerReportEngine` (Lab-04) now uses `BoundedBuffer` instead of `ArrayBlockingQueue` (poison pill kept). `ProducerConsumerBoundedBufferTest` shows its report equals `SequentialReportEngine`; the old `EngineEqualityTest` and `ChallengeEnginesTest` also still pass.
- Optional JMH comparison: done, see the table at the end.

## Why `while` and not `if` around `wait()`?

After `wait()` returns, the condition is not guaranteed to be true. Another thread may have taken the item or filled the last slot between the notification and the moment this thread got the lock back, and a thread can also wake up spuriously. With `if` it would continue (and take from an empty queue or add to a full one); with `while` it checks the condition again and waits again if needed.

## Why `notifyAll` and not `notify` in the first version?

There is only one wait set, and producers and consumers wait in it together. `notify()` wakes one arbitrary thread: it can be a producer when the buffer is still full (it goes back to waiting), and the consumer that was needed is never woken. All threads can end up waiting: a lost wake-up and a hang. `notifyAll()` wakes everybody; each re-checks its own condition in the `while`, so the right ones continue.

## Why is `signal` enough in the second version?

There are two separate wait sets: `notEmpty` holds only consumers and `notFull` holds only producers. After a `put` we signal `notEmpty`, so the thread that wakes is always a consumer that can use the new item; after a `take` we signal `notFull`, so it is a producer that can use the free slot. One new item or one free slot can serve only one thread, so waking one is enough and nobody is woken in vain.

## Speed comparison (JMH 1.37)

`QueueBenchmark` (in `src/test`): 4 producers and 4 consumers move 4 x 25,000 numbers through a buffer of 16 slots; average time of one complete transfer. JMH settings: 1 fork, 3 warm-up and 5 measured iterations of 1 s each. Same CPU as above (i5-13420H, 8 cores / 12 threads, JDK 25); the machine was not idle.

| Queue | Score (ms per transfer) | Error (99.9 %) |
|---|---:|---:|
| `ArrayBlockingQueue` | 185.8 | +- 36.0 |
| `BoundedBuffer` (`synchronized`, `notifyAll`) | 192.3 | +- 226.0 |
| `ConditionBuffer` (`ReentrantLock`, 2 conditions) | 174.4 | +- 19.9 |

The three results are within each other's error, so I cannot say that one queue is faster; `BoundedBuffer` has a very large error (its time varies a lot between iterations, probably because `notifyAll` wakes every waiting thread each time). All three are lock-based and all eight threads fight for one lock, so the cost is dominated by contention and thread hand-over, not by the queue code. `ArrayBlockingQueue` is itself a `ReentrantLock` with two conditions, which is what `ConditionBuffer` copies.

How to run: `mvn -q test-compile`, then run `edu.itc.salesreport.engine.QueueBenchmark` with `target/test-classes`, `target/classes` and the test classpath (`mvn dependency:build-classpath`) on the classpath. The JMH dependencies are `test` scope; the compiler plugin needs `-proc:full` because JDK 23+ no longer runs annotation processors from the classpath by default.
