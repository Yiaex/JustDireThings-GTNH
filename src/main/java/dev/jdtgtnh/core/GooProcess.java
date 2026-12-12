package dev.jdtgtnh.core;

/**
 * The server is the only writer. A face finishing its countdown becomes eligible for
 * replacement on the next check, as in JDT's checkSides() followed by tickCounters().
 * Input keys are stable across saves, never runtime numeric block IDs.
 */
public final class GooProcess {
    public static final int FACES = 6;
    private static final int[] SPEED = {0, 1, 2, 5, 10};
    private final GooRule[] jobs = new GooRule[FACES];
    private final int[] remaining = new int[FACES];
    private final int[] inputs = new int[FACES];
    private boolean alive;
    private int busy;
    private int completed;
    private int changes;

    public interface Environment {
        boolean loaded(int face);
        GooRule match(int face);
        int inputKey(int face);
        boolean replace(int face, GooRule rule, int key);
        boolean exhaust();
    }

    public boolean alive() { return alive; }
    public boolean busy() { return busy != 0; }
    public int completedFaces() { return completed; }
    public int remaining(int side) { return jobs[side] == null ? -1 : remaining[side]; }
    public GooRule job(int side) { return jobs[side]; }
    public static int speed(int tier) { return SPEED[tier]; }

    /** Returns true only when the caller should complete a single feeding transaction. */
    public boolean feed(int tier, int foodTier) {
        if (alive || tier != foodTier || tier < 1 || tier > 4) return false;
        alive = true;
        return true;
    }

    private void clear(int face) {
        jobs[face] = null;
        inputs[face] = 0;
        remaining[face] = 0;
        busy &= ~(1 << face);
        changes |= 1 << face;
    }

    /** No allocations on the tick path. The returned mask marks changes worth syncing. */
    public int tick(int tier, Environment env) {
        changes = completed = 0;
        if (!alive && !busy()) return 0;
        int rate = speed(tier);
        for (int face = 0; face < FACES; face++) {
            if ((!alive && jobs[face] == null) || !env.loaded(face)) continue;
            GooRule rule = env.match(face);
            if (rule == null || rule.tier > tier) {
                if (jobs[face] != null) clear(face);
                continue;
            }
            int key = env.inputKey(face);
            if (jobs[face] != rule || inputs[face] != key) {
                clear(face);
                if (!alive) continue;
                jobs[face] = rule;
                inputs[face] = key;
                remaining[face] = rule.duration;
                busy |= 1 << face;
            } else if (remaining[face] == 0) {
                // Even a denied write clears this attempt. Never reroll or consume a feed on failure.
                clear(face);
                if (env.replace(face, rule, key)) {
                    completed |= 1 << face;
                    if (alive && env.exhaust()) alive = false;
                }
                continue;
            }
            remaining[face] = Math.max(0, remaining[face] - rate);
        }
        return changes;
    }

    public int[] save() {
        int[] data = new int[2 + FACES * 3];
        data[0] = 1;
        data[1] = alive ? 1 : 0;
        for (int side = 0; side < FACES; side++) {
            if (jobs[side] == null) continue;
            int i = 2 + side * 3;
            data[i] = jobs[side].id;
            data[i + 1] = remaining[side];
            data[i + 2] = inputs[side];
        }
        return data;
    }

    public void restore(int[] data) {
        for (int side = 0; side < FACES; side++) clear(side);
        alive = false;
        completed = changes = 0;
        if (data == null || data.length != 2 + FACES * 3 || data[0] != 1) return;
        alive = data[1] == 1;
        for (int side = 0; side < FACES; side++) {
            int i = 2 + side * 3;
            GooRule rule = GooRule.byId(data[i]);
            if (rule == null || data[i + 1] < 0 || data[i + 1] > rule.duration) continue;
            jobs[side] = rule;
            remaining[side] = data[i + 1];
            inputs[side] = data[i + 2];
            busy |= 1 << side;
        }
    }
}
