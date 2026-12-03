package edu.itc.salesreport.engine;

import edu.itc.salesreport.model.MonthlyReport;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Lab-04 Task 4: the calling thread reads the files (producer); N consumer
 * threads parse them. A bounded queue sits in between; one poison pill per
 * consumer ends the run.
 */
public final class ProducerConsumerReportEngine implements ReportEngine {
    private final int consumers;
    private final int capacity;

    public ProducerConsumerReportEngine(int consumers, int capacity) {
        this.consumers = consumers;
        this.capacity = capacity;
    }

    @Override
    public MonthlyReport generate(YearMonth month, Path dataDir) {
        BlockingBuffer<FileContent> queue = new BoundedBuffer<>(capacity);   // Lab-05 challenge
        try (ExecutorService pool = Executors.newFixedThreadPool(consumers)) {
            // 1. start the consumers; each one returns its own MonthAggregator
            List<Future<MonthAggregator>> parts = new ArrayList<>();
            for (int i = 0; i < consumers; i++) {
                parts.add(pool.submit(() -> consume(queue)));
            }
            // 2. this thread is the producer
            try {
                for (Path file : DataFiles.list(month, dataDir)) {
                    FileContent content = DataFiles.read(file);
                    queue.put(content);                 // waits while the queue is full
                }
            } finally {
                // one pill per consumer, also after a read error: otherwise the
                // consumers wait for ever in take() and the pool never closes
                for (int i = 0; i < consumers; i++) {
                    queue.put(FileContent.POISON);
                }
            }
            // 3. combine the results of the consumers
            MonthAggregator total = new MonthAggregator();
            for (Future<MonthAggregator> part : parts) {
                total.merge(part.get());
            }
            return total.toReport(month);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("a consumer failed", e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted", e);
        }
    }

    /** One consumer: takes files until it takes a poison pill. */
    private MonthAggregator consume(BlockingBuffer<FileContent> queue)
            throws InterruptedException {
        MonthAggregator mine = new MonthAggregator();   // only this thread uses it
        while (true) {
            FileContent content = queue.take();         // waits while the queue is empty
            if (content == FileContent.POISON) {
                break;
            }
            DataFiles.parse(content, mine);
        }
        return mine;
    }
}
