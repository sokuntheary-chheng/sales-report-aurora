package edu.itc.salesreport.engine;

/** A bounded queue that blocks producers when full and consumers when empty. */
public interface BlockingBuffer<T> {
    void put(T item) throws InterruptedException;

    T take() throws InterruptedException;
}
