package dev.jdtgtnh.core;

import org.junit.Test;
import static org.junit.Assert.*;

public class TickBudgetTest {
    @Test public void overrunStopsOtherFieldsAndResetsNextTick() {
        TickBudget b=new TickBudget();
        assertEquals(1000000L,b.allowance(0));
        b.spend(5000000L);
        assertEquals(0L,b.allowance(0));
        assertEquals(1000000L,b.allowance(1));
    }
    @Test public void sharesAcrossSixtyFourFields() {
        TickBudget b=new TickBudget();
        for (int i=0;i<64;i++) b.allowance(1);
        for (int i=0;i<64;i++) {
            long share=b.allowance(2);
            assertEquals(62500L,share);
            b.spend(share);
        }
        assertEquals(0L,b.allowance(2));
    }
}
