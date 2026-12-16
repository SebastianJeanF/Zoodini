package org.jbox2d.common;

/** Replace the GWT-only native clock with TeaVM's monotonic Java clock. */
public class Timer {
    private long start = System.nanoTime();
    public void reset() { start = System.nanoTime(); }
    public float getMilliseconds() { return (System.nanoTime() - start) / 1_000_000f; }
}
