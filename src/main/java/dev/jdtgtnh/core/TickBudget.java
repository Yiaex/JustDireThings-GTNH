package dev.jdtgtnh.core;

/** Server thread only. One shared allowance for non-GT fields across all dimensions. */
public final class TickBudget {
    private static final long TOTAL=4_000_000L, TARGET=1_000_000L;
    private int tick, seen, expected;
    private long remaining;

    public long allowance(int serverTick) {
        if (serverTick!=tick || seen==0) {
            tick=serverTick;
            expected=seen;
            seen=0;
            remaining=TOTAL;
        }
        // Share remaining work across the previous tick's population. Redistribute unused slices.
        seen++;
        return Math.min(TARGET, remaining/Math.max(1,expected-seen+1));
    }
    public void spend(long elapsed) {
        remaining=Math.max(0L,remaining-Math.max(0L,elapsed));
    }
}
