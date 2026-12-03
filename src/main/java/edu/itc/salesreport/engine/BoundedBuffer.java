package edu.itc.salesreport.engine;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * A small blocking queue built with wait/notifyAll (challenge).
 * Guard: "items" is only used while holding the lock of "this".
 */
public final class BoundedBuffer<T> implements BlockingBuffer<T> {
    private final Deque<T> items = new ArrayDeque<>();   // guarded by this
    private final int capacity;

    public BoundedBuffer(int capacity) {
        this.capacity = capacity;
    }

    @Override
    public synchronized void put(T item) throws InterruptedException {
        while (items.size() == capacity) {      // while, not if: re-check after waking
            wait();
        }
        items.addLast(item);
        notifyAll();                            // a consumer may be waiting
    }

    @Override
    public synchronized T take() throws InterruptedException {
        while (items.isEmpty()) {
            wait();
        }
        T item = items.removeFirst();
        notifyAll();                            // a producer may be waiting
        return item;
    }
}
