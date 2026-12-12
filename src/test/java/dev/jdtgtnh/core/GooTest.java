package dev.jdtgtnh.core;

import org.junit.Test;

public final class GooTest {
    @Test public void allTiersAndRecipes() {
        for (GooRule rule : GooRule.values()) {
            for (int tier = 1; tier <= 4; tier++) new GooRegression().timing(rule, tier);
        }
    }

    @Test public void parallelFacesAndReload() { new GooRegression().sixSides(); }

    @Test public void interruptsAndDeniedWrites() { new GooRegression().interruption(); }
}
