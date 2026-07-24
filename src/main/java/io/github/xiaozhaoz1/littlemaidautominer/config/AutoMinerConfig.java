package io.github.xiaozhaoz1.littlemaidautominer.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class AutoMinerConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue SEARCH_RADIUS;
    public static final ModConfigSpec.IntValue VERTICAL_SEARCH_RANGE;
    public static final ModConfigSpec.IntValue SCAN_INTERVAL_TICKS;
    public static final ModConfigSpec.IntValue MAX_VEIN_SIZE;
    public static final ModConfigSpec.IntValue DURABILITY_RESERVE;
    public static final ModConfigSpec.IntValue TICKS_PER_BLOCK;
    public static final ModConfigSpec.DoubleValue MOVEMENT_SPEED;
    public static final ModConfigSpec.DoubleValue MINING_REACH;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("auto_mining");

        SEARCH_RADIUS = builder
                .comment("Maximum horizontal ore search radius. A maid home restriction can reduce this range.")
                .defineInRange("searchRadius", 16, 4, 32);
        VERTICAL_SEARCH_RANGE = builder
                .comment("Vertical ore search distance above and below the maid or work point.")
                .defineInRange("verticalSearchRange", 8, 1, 16);
        SCAN_INTERVAL_TICKS = builder
                .comment("Base delay between ore searches. Actual TLM scheduling adds a small random delay.")
                .defineInRange("scanIntervalTicks", 40, 5, 600);
        MAX_VEIN_SIZE = builder
                .comment("Maximum number of connected, identical ore blocks mined in one vein.")
                .defineInRange("maxVeinSize", 32, 1, 256);
        DURABILITY_RESERVE = builder
                .comment("Stop before the pickaxe reaches this remaining durability.")
                .defineInRange("durabilityReserve", 1, 0, 100);
        TICKS_PER_BLOCK = builder
                .comment("Delay between blocks while mining a vein.")
                .defineInRange("ticksPerBlock", 10, 1, 200);
        MOVEMENT_SPEED = builder
                .comment("Maid movement speed while approaching ore.")
                .defineInRange("movementSpeed", 0.6, 0.1, 1.5);
        MINING_REACH = builder
                .comment("Spherical mining reach measured from the maid's feet to the ore block center.")
                .defineInRange("miningReach", 4.0, 2.0, 6.0);

        builder.pop();
        SPEC = builder.build();
    }

    private AutoMinerConfig() {
    }
}
