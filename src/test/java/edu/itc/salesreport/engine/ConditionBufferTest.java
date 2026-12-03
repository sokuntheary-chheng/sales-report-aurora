package edu.itc.salesreport.engine;

import org.junit.jupiter.api.RepeatedTest;

class ConditionBufferTest {
    @RepeatedTest(10)
    void everyItemArrivesExactlyOnce() {
        BufferTestSupport.everyItemArrivesExactlyOnce(new ConditionBuffer<>(16));
    }
}
