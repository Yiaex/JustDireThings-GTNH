// SPDX-License-Identifier: GPL-3.0-only
package dev.jdtgtnh.core;

import org.junit.Test;
import static org.junit.Assert.*;

public final class TimeGrantTest {
    @Test public void noSecondGrantOrCarryOver() {
        TimeGrant g = new TimeGrant();
        assertEquals(0, g.take(23, 8));
        g.offer(23, 7, 8);
        g.offer(23, 7, 8);
        assertEquals(7, g.take(23, 8));
        assertEquals(0, g.take(23, 8));
        g.offer(23, 8, 16);
        assertEquals(0, g.take(24, 9));
        g.offer(24, 8, 16);
        assertEquals(0, g.take(24, 10));
        assertEquals(0, g.take(24, 9));
        g.offer(25, 9, Integer.MAX_VALUE);
        assertEquals(255, g.take(25, 10));
    }
    @Test public void normalTickOwnsCompletion() {
        for (int rate = 2; rate <= 256; rate *= 2) {
            for (int length = 1; length <= 1024; length++) {
                int progress = 0, paid = 0;
                while (progress < length) {
                    int before = TimeGrant.beforeIncrement(progress, length, rate - 1);
                    assertTrue(before >= progress && before < length);
                    progress = before + 1;
                    ++paid;
                }
                assertEquals((length + rate - 1) / rate, paid);
                assertEquals(length, progress);
            }
        }
    }
    @Test public void noStutterBypassOrOverflow() {
        for (int i = -100; i < 0; i++) assertEquals(i, TimeGrant.beforeIncrement(i, 120, 255));
        assertEquals(0, TimeGrant.beforeIncrement(0, 0, 255));
        assertEquals(0, TimeGrant.beforeIncrement(0, 1, 255));
        assertEquals(100, TimeGrant.beforeIncrement(100, 100, 255));
        assertEquals(Integer.MAX_VALUE-1, TimeGrant.beforeIncrement(Integer.MAX_VALUE-7, Integer.MAX_VALUE, 255));
    }
    @Test public void assemblyStopsAtBoundary() {
        assertEquals(-1, TimeGrant.slice(-1, 255));
        assertEquals(0, TimeGrant.slice(0, 255));
        assertEquals(1, TimeGrant.slice(1, 7));
        assertEquals(1, TimeGrant.slice(64, 255));
        assertEquals(93, TimeGrant.slice(100, 7));
    }
    @Test public void computationRequiresRealData() {
        assertEquals(700, TimeGrant.research(700, 0, 0, 31));
        assertEquals(700, TimeGrant.research(700, 15, 16, 31));
        assertEquals(204, TimeGrant.research(700, 16, 16, 31));
        assertEquals(0, TimeGrant.research(Long.MAX_VALUE, Long.MAX_VALUE, 1, 255));
        assertEquals(0, TimeGrant.research(1, 1, 1, 255));
    }
}
