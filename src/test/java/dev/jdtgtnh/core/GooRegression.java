package dev.jdtgtnh.core;

import java.util.Arrays;

/** Runs with plain Java 8+, without Minecraft, a network connection or a test framework. */
public final class GooRegression implements GooProcess.Environment {
    private final GooRule[] input = new GooRule[6];
    private int key = 1;
    private int loaded = 63;
    private int replaced;
    private int rolls;
    private boolean die;
    private boolean allow = true;
    private GooProcess goo = new GooProcess();

    public boolean loaded(int face) { return (loaded & (1 << face)) != 0; }
    public GooRule match(int face) { return input[face]; }
    public int inputKey(int face) { return key; }
    public boolean replace(int face, GooRule rule, int knownKey) {
        check(rule == input[face] && key == knownKey, "stale replacement");
        if (!allow) return false;
        input[face] = null;
        replaced++;
        return true;
    }
    public boolean exhaust() { rolls++; return die; }

    private static void check(boolean value, String name) {
        if (!value) throw new AssertionError(name);
    }

    void ticks(int tier, int n) {
        for (int i = 0; i < n; i++) goo.tick(tier, this);
    }

    void timing(GooRule rule, int tier) {
        input[0] = rule;
        ticks(tier, 2);
        check(!goo.busy(), "exhausted at placement");
        for (int food = 0; food <= 5; food++) {
            if (food != tier) check(!goo.feed(tier, food), "wrong feed");
        }
        check(goo.feed(tier, tier) && !goo.feed(tier, tier), "exactly one feed");
        int[] expectedRate = {0, 1, 2, 5, 10};
        int ticks = rule.duration / expectedRate[tier];
        ticks(tier, ticks);
        check(replaced == 0 && goo.remaining(0) == (tier < rule.tier ? -1 : 0), "duration " + rule);
        ticks(tier, 1);
        check(replaced == (tier >= rule.tier ? 1 : 0) && goo.alive(), "tier gate " + rule);
    }

    void sixSides() {
        Arrays.fill(input, GooRule.TITANIUM);
        die = true;
        goo.feed(4, 4);
        ticks(4, 470);
        loaded = 31;
        ticks(4, 11);
        check(replaced == 5 && goo.completedFaces() == 31 && rolls == 1 && !goo.alive(), "exhaustion");
        input[0] = GooRule.COAL;
        int[] saved = goo.save();
        goo = new GooProcess();
        goo.restore(saved);
        check(goo.remaining(5) == 100 && !goo.alive(), "resume exhausted");
        loaded = 63;
        ticks(4, 11);
        check(replaced == 6 && !goo.busy() && rolls == 1 && input[0] == GooRule.COAL, "in-flight faces");
        goo.feed(4, 4);
        ticks(4, 241);
        check(replaced == 7 && !goo.alive(), "refeed");
    }

    void interruption() {
        input[1] = GooRule.COAL;
        goo.feed(2, 2);
        ticks(2, 1200);
        input[1] = GooRule.GOLD;
        ticks(2, 1);
        check(replaced == 0 && goo.remaining(1) == 2398, "different recipe");
        ticks(2, 100);
        key++;
        ticks(2, 1);
        check(goo.remaining(1) == 2398, "different block variant");
        input[1] = null;
        ticks(2, 1);
        check(!goo.busy(), "air cancels");
        input[1] = GooRule.REFINE_TWO;
        allow = false;
        die = true;
        ticks(2, 1201);
        check(goo.alive() && replaced == 0 && rolls == 0 && !goo.busy(), "permission denied");
        int[] corrupt = goo.save();
        corrupt[2] = 1;
        corrupt[3] = -1;
        corrupt[5] = 900;
        goo.restore(corrupt);
        check(!goo.busy(), "invalid save");
        goo.restore(new int[0]);
        check(!goo.busy() && !goo.alive(), "truncated save");
    }

    public static void main(String[] args) {
        for (GooRule rule : GooRule.values()) {
            for (int tier = 1; tier <= 4; tier++) new GooRegression().timing(rule, tier);
        }
        new GooRegression().sixSides();
        new GooRegression().interruption();
        System.out.println("PASS: 60 tier/rule combinations, feeding, expiry, parallelism, unload, NBT payload and denied writes.");
    }
}
