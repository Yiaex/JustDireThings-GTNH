package dev.jdtgtnh.gear;

import dev.jdtgtnh.Balance;

import java.util.Locale;

/** Costs, input modes and triggers from JDT Ability at 596d780. */
public enum Ability {
    MOBSCANNER(Mode.TOGGLE, 10, 500, Trigger.USE),
    OREMINER(Mode.TOGGLE, 1, 50, Trigger.PASSIVE),
    ORESCANNER(Mode.TOGGLE, 10, 500, Trigger.USE),
    LAWNMOWER(Mode.TOGGLE, 1, 50, Trigger.USE),
    SKYSWEEPER(Mode.TOGGLE, 1, 50, Trigger.PASSIVE),
    TREEFELLER(Mode.TOGGLE, 1, 50, Trigger.PASSIVE),
    LEAFBREAKER(Mode.TOGGLE, 1, 50, Trigger.USE_ON),
    RUNSPEED(Mode.SLIDER, 1, 5, Trigger.PASSIVE_TICK),
    WALKSPEED(Mode.SLIDER, 1, 5, Trigger.PASSIVE_TICK),
    STEPHEIGHT(Mode.TOGGLE, 1, 5, Trigger.PASSIVE),
    JUMPBOOST(Mode.SLIDER, 1, 5, Trigger.PASSIVE),
    MINDFOG(Mode.TOGGLE, 1, 50, Trigger.PASSIVE),
    INVULNERABILITY(Mode.SLIDER, 25, 5000, Trigger.USE_COOLDOWN),
    POTIONARROW(Mode.TOGGLE, 1, 50, Trigger.PASSIVE),
    SMELTER(Mode.TOGGLE, 1, 50, Trigger.PASSIVE),
    SMOKER(Mode.TOGGLE, 1, 50, Trigger.PASSIVE),
    HAMMER(Mode.CYCLE, 1, 50, Trigger.PASSIVE),
    LAVAREPAIR(Mode.TOGGLE, 0, 0, Trigger.PASSIVE),
    CAUTERIZEWOUNDS(Mode.TOGGLE, 30, 1500, Trigger.USE_COOLDOWN),
    AIRBURST(Mode.SLIDER, 1, 250, Trigger.USE),
    SWIMSPEED(Mode.SLIDER, 1, 5, Trigger.PASSIVE_TICK),
    GROUNDSTOMP(Mode.SLIDER, 25, 5000, Trigger.USE_COOLDOWN),
    EXTINGUISH(Mode.SLIDER, 25, 5000, Trigger.PASSIVE_TICK_COOLDOWN),
    STUPEFY(Mode.SLIDER, 25, 5000, Trigger.USE_COOLDOWN),
    SPLASH(Mode.TOGGLE, 20, 250, Trigger.PASSIVE),
    POLYMORPH_RANDOM(Mode.TOGGLE, 10, 1000, Trigger.USE),
    DROPTELEPORT(Mode.TOGGLE, 2, 100, Trigger.PASSIVE),
    VOIDSHIFT(Mode.SLIDER, 1, 50, Trigger.USE),
    NEGATEFALLDAMAGE(Mode.SLIDER, 1, 50, Trigger.PASSIVE),
    NIGHTVISION(Mode.SLIDER, 1, 25, Trigger.PASSIVE),
    ELYTRA(Mode.SLIDER, 1, 1000, Trigger.PASSIVE),
    DECOY(Mode.SLIDER, 25, 5000, Trigger.USE_COOLDOWN),
    LINGERING(Mode.TOGGLE, 50, 1000, Trigger.PASSIVE),
    HOMING(Mode.TOGGLE, 50, 2000, Trigger.PASSIVE),
    WATERBREATHING(Mode.TOGGLE, 50, 500, Trigger.PASSIVE_TICK),
    OREXRAY(Mode.TOGGLE, 100, 5000, Trigger.USE),
    GLOWING(Mode.TOGGLE, 100, 5000, Trigger.USE),
    INSTABREAK(Mode.TOGGLE, 2, 250, Trigger.PASSIVE),
    ECLIPSEGATE(Mode.SLIDER, 1, 250, Trigger.USE_ON),
    DEATHPROTECTION(Mode.SLIDER, 25, 450000, Trigger.PASSIVE_COOLDOWN),
    DEBUFFREMOVER(Mode.SLIDER, 25, 50000, Trigger.USE_COOLDOWN),
    EARTHQUAKE(Mode.SLIDER, 25, 50000, Trigger.USE_COOLDOWN),
    NOAI(Mode.SLIDER, 25, 100000, Trigger.USE_COOLDOWN),
    FLIGHT(Mode.SLIDER, 1, 100, Trigger.PASSIVE_TICK),
    LAVAIMMUNITY(Mode.SLIDER, 1, 1000, Trigger.PASSIVE),
    PHASE(Mode.SLIDER, 1, 50000, Trigger.PASSIVE),
    TIMEPROTECTION(Mode.SLIDER, 1, 5000, Trigger.PASSIVE),
    POLYMORPH_TARGET(Mode.TOGGLE, 10, 50000, Trigger.USE),
    EPICARROW(Mode.SLIDER, 25, 100000, Trigger.USE_COOLDOWN);

    public enum Mode { TOGGLE, SLIDER, CYCLE }
    public enum Trigger { USE, PASSIVE, USE_ON, PASSIVE_TICK, USE_COOLDOWN, PASSIVE_TICK_COOLDOWN, PASSIVE_COOLDOWN }
    public final Mode mode;
    public final Trigger trigger;
    public final int durability, energy;
    public final String key;

    Ability(Mode mode, int durability, int energy, Trigger trigger) {
        this.mode = mode;
        this.durability = durability;
        this.energy = energy;
        this.trigger = trigger;
        this.key = name().equals("TIMEPROTECTION") ? "time_protection" : name().toLowerCase(Locale.ROOT);
    }

    public int energyCost(boolean hint) {
        Balance setting=this==POLYMORPH_RANDOM?Balance.RANDOM_RF:this==POLYMORPH_TARGET?Balance.TARGET_RF:null;
        return setting==null?energy:hint?setting.hint():setting.get();
    }
    public boolean innate() {
        return this == LAVAREPAIR || this == AIRBURST || this == VOIDSHIFT || this == ECLIPSEGATE
            || this == POLYMORPH_RANDOM || this == POLYMORPH_TARGET;
    }

    public boolean command() {
        return trigger == Trigger.USE || trigger == Trigger.USE_COOLDOWN || trigger == Trigger.USE_ON;
    }

    public static Ability forUpgrade(String id) {
        for (Ability a : values()) if (("upgrade_" + a.key).equals(id)) return a;
        return null;
    }
}
