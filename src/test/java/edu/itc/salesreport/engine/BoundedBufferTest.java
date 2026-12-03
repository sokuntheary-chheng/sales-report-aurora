package edu.itc.salesreport.engine;

import org.junit.jupiter.api.RepeatedTest;

class BoundedBufferTest {
    @RepeatedTest(10)
    void everyItemArrivesExactlyOnce() {
        BufferTestSupport.everyItemArrivesExactlyOnce(new BoundedBuffer<>(16));
    }
}
