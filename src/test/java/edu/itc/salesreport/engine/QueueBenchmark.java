package edu.itc.salesreport.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.OptionsBuilder;

/**
 * Challenge step 6: 4 producers and 4 consumers move 4 x 25,000 numbers through a
 * buffer of 16 slots. Run: mvn -q test-compile, then
 * java -cp "target/test-classes;target/classes;<jmh jars>" ...QueueBenchmark (see lab05/challenge.md).
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class QueueBenchmark {
    static final int PRODUCERS = 4;
    static final int CONSUMERS = 4;
    static final int ITEMS = 25_000;
    static final Long POISON = -1L;

    @Param({"ArrayBlockingQueue", "BoundedBuffer", "ConditionBuffer"})
    public String impl;

    private BlockingBuffer<Long> create() {
        return switch (impl) {
            case "BoundedBuffer" -> new BoundedBuffer<>(16);
            case "ConditionBuffer" -> new ConditionBuffer<>(16);
            default -> {
                ArrayBlockingQueue<Long> q = new ArrayBlockingQueue<>(16);
                yield new BlockingBuffer<Long>() {
                    public void put(Long x) throws InterruptedException {
                        q.put(x);
                    }

                    public Long take() throws InterruptedException {
                        return q.take();
                    }
                };
            }
        };
    }

    @Benchmark
    public long transfer() throws InterruptedException {
        BlockingBuffer<Long> buffer = create();
        AtomicLong sum = new AtomicLong();
        List<Thread> producers = new ArrayList<>();
        List<Thread> consumers = new ArrayList<>();
        for (int p = 0; p < PRODUCERS; p++) {
            producers.add(Thread.ofPlatform().start(() -> {
                try {
                    for (long i = 1; i <= ITEMS; i++) {
                        buffer.put(i);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));
        }
        for (int c = 0; c < CONSUMERS; c++) {
            consumers.add(Thread.ofPlatform().start(() -> {
                try {
                    for (Long x = buffer.take(); !x.equals(POISON); x = buffer.take()) {
                        sum.addAndGet(x);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));
        }
        for (Thread t : producers) {
            t.join();
        }
        for (int c = 0; c < CONSUMERS; c++) {
            buffer.put(POISON);
        }
        for (Thread t : consumers) {
            t.join();
        }
        return sum.get();
    }

    public static void main(String[] args) throws Exception {
        new Runner(new OptionsBuilder().include(QueueBenchmark.class.getSimpleName()).build()).run();
    }
}
