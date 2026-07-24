package io.github.xiaozhaoz1.littlemaidautominer;

import io.github.xiaozhaoz1.littlemaidautominer.config.AutoMinerConfig;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(LittleMaidAutoMiner.MOD_ID)
public final class LittleMaidAutoMiner {
    public static final String MOD_ID = "littlemaid_auto_miner";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public LittleMaidAutoMiner(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, AutoMinerConfig.SPEC);
    }
}
