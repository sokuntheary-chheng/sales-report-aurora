package edu.itc.salesreport.bench;

import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/** Lab-04 Task 3: 2,000 tasks that each wait 100 ms, on platform and virtual threads. */
public final class SleepExperiment {
    static final int TASKS = 2_000;

    private SleepExperiment() {
    }

    /** Stands for a slow call, for example to a branch server. */
    static void waitForBranchServer() {
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Runs TASKS waiting tasks on the executor, closes it, returns the time in ms. */
    static long runTasks(ExecutorService executor) {
        long start = System.currentTimeMillis();
        try (executor) {                        // close() waits for all tasks
            for (int i = 0; i < TASKS; i++) {
                executor.submit(SleepExperiment::waitForBranchServer);
            }
        }
        return System.currentTimeMillis() - start;
    }

    /** 1 warm-up run, then the median of 5 runs, each on a new executor. */
    static long median(Supplier<ExecutorService> newExecutor) {
        runTasks(newExecutor.get());
        long[] times = new long[5];
        for (int i = 0; i < times.length; i++) {
            times[i] = runTasks(newExecutor.get());
        }
        Arrays.sort(times);
        return times[2];
    }

    public static void main(String[] args) {
        System.out.println(TASKS + " tasks of 100 ms each, median of 5 runs:");
        System.out.println("platform pool, 100 threads: "
                + median(() -> Executors.newFixedThreadPool(100)) + " ms");
        System.out.println("platform pool, 500 threads: "
                + median(() -> Executors.newFixedThreadPool(500)) + " ms");
        System.out.println("virtual thread per task:    "
                + median(() -> Executors.newVirtualThreadPerTaskExecutor()) + " ms");
    }
}
