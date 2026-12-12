// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.core;

/**
 * Permission for a single normal machine tick to advance its current job.
 * This contains no energy or inventory access and is never serialized by GT.
 */
public final class TimeGrant {
    private long worldTick;
    private long nextMachineTick;
    private int bonus;

    public void offer(long now, long machineTick, int rate) {
        worldTick = now;
        nextMachineTick = machineTick + 1;
        // Duplicate fields on a single machine must not add their rates.
        bonus = Math.min(256, Math.max(1, rate)) - 1;
    }

    public int take(long now, long machineTick) {
        int n = bonus;
        bonus = 0;
        return now == worldTick && machineTick == nextMachineTick ? n : 0;
    }

    public boolean pending() { return bonus > 0; }

    /** GT performs the final ++progress and calls its own normal completion path. */
    public static int beforeIncrement(int current, int duration, int extra) {
        if (current < 0 || duration <= 1 || current >= duration || extra <= 0) return current;
        return current + Math.min(duration - 1 - current, extra);
    }

    /** Only use the computation from a valid data packet that the station already accepted. */
    public static long research(long remaining, long available, long required, int extra) {
        if (remaining <= 0 || available <= 0 || available < required || extra <= 0) return remaining;
        if (available > remaining / extra) return 0;
        return remaining - available * extra;
    }

    /** Positive slices are paid for this tick. GT alone may transfer or finish a slice. */
    public static int slice(int remaining, int extra) {
        return remaining > 1 && extra > 0 ? Math.max(1, remaining - extra) : remaining;
    }
}
