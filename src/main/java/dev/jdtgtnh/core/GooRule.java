package dev.jdtgtnh.core;

/** Explicit save IDs must never be reassigned when a rule is removed or reordered. */
public enum GooRule {
    IRON(1, 1, 2400),
    COAL(2, 1, 2400),
    CHARCOAL(3, 1, 2400),
    GOLD(4, 2, 2400),
    FUEL_TWO(5, 2, 2400),
    DIAMOND(6, 3, 4800),
    FUEL_THREE(7, 3, 4800),
    TITANIUM(8, 4, 4800),
    FUEL_FOUR(9, 4, 4800),
    REFINE_TWO(10, 2, 2400),
    REFINE_THREE(11, 3, 2400),
    REFINE_FOUR(12, 4, 2400),
    STABILIZE(13, 3, 2400),
    AMETHYST(14, 4, 4800),
    RESEED(15, 4, 4800);

    public final int id;
    public final int tier;
    public final int duration;
    private static final GooRule[] INDEX = new GooRule[256];

    static {
        for (GooRule rule : values()) {
            if (INDEX[rule.id] != null) throw new IllegalStateException("Duplicate goo rule ID");
            INDEX[rule.id] = rule;
        }
    }

    GooRule(int id, int tier, int duration) {
        this.id = id;
        this.tier = tier;
        this.duration = duration;
    }

    public static GooRule byId(int id) {
        return id < 1 || id >= INDEX.length ? null : INDEX[id];
    }
}
