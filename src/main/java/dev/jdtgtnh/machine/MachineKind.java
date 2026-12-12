package dev.jdtgtnh.machine;

import dev.jdtgtnh.Content;
import cpw.mods.fml.common.registry.GameRegistry;

public enum MachineKind {
    BREAKER("blockbreakert1", 1), BREAKER_2("blockbreakert2", 1, 500),
    PLACER("blockplacert1", 1), PLACER_2("blockplacert2", 1, 500),
    CLICKER("clickert1", 1), CLICKER_2("clickert2", 1, 250),
    SENSOR("sensort1", 0), SENSOR_2("sensort2", 0, 2),
    DROPPER("droppert1", 1), DROPPER_2("droppert2", 9, 25),
    FLUID_PLACE("fluidplacert1", 1, 0, 0, 8000), FLUID_PLACE_2("fluidplacert2", 1, 500, 100000, 32000),
    FLUID_COLLECT("fluidcollectort1", 1, 0, 0, 8000), FLUID_COLLECT_2("fluidcollectort2", 1, 500, 100000, 32000),
    SWAPPER("blockswappert1", 0), SWAPPER_2("blockswappert2", 0, 50),
    GENERATOR("generatort1", 2, 0, 1000000, 0), FUEL_GENERATOR("generatorfluidt1", 2, 0, 5000000, 4000),
    TRANSMITTER("energytransmitter", 1, 0, 1000000, 0), COLLECTOR("itemcollector", 0),
    ACCESSOR("playeraccessor", 0), HOLDER("inventory_holder", 40),
    XP("experienceholder", 1, 0, 0, 2000000000), PARADOX("paradoxmachine", 1, 0, 10000000, 16000);

    public final String id;
    public final int slots, cost, capacity, tank;
    public MachineBlock block;

    MachineKind(String id, int slots) { this(id, slots, 0, 0, 0); }
    MachineKind(String id, int slots, int cost) { this(id, slots, cost, 100000, 0); }
    MachineKind(String id, int slots, int cost, int capacity, int tank) {
        this.id = id;
        this.slots = slots;
        this.cost = cost;
        this.capacity = capacity;
        this.tank = tank;
    }

    public boolean generator() { return this == GENERATOR || this == FUEL_GENERATOR; }
    public boolean sensor() { return this == SENSOR || this == SENSOR_2; }
    public boolean swapper() { return this == SWAPPER || this == SWAPPER_2; }
    public boolean area() { return cost > 0 || this == COLLECTOR || this == TRANSMITTER || this == XP || this == PARADOX; }
    public boolean filter() { return cost > 0 || sensor() || this == COLLECTOR; }
    public boolean directional() { return ordinal() < TRANSMITTER.ordinal() || this == PARADOX; }
    public int group() { return ordinal() < GENERATOR.ordinal() ? ordinal() & ~1 : ordinal(); }
    public int modes() {
        switch (this) {
            case CLICKER: case CLICKER_2: return 6;
            case SENSOR: case SENSOR_2: return 7;
            case SWAPPER: case SWAPPER_2: return 3;
            case DROPPER: case DROPPER_2: case COLLECTOR: case XP: case HOLDER: return 2;
            case ACCESSOR: return 5;
            case PARADOX: return 3;
            default: return 1;
        }
    }

    public static void register() {
        for (MachineKind kind : values()) kind.block = Content.block(kind.id, new MachineBlock(kind));
        Content.item("ferricore_wrench", new MachineTool(false));
        Content.item("machinesettingscopier", new MachineTool(true), "machine_settings_copier");
        GameRegistry.registerTileEntity(MachineTile.class, "justdirethings:machine");
    }
}
