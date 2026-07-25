package io.github.whubaozi.littlemaidautominer.compat;

import com.github.tartaricacid.touhoulittlemaid.api.ILittleMaid;
import com.github.tartaricacid.touhoulittlemaid.api.LittleMaidExtension;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import io.github.whubaozi.littlemaidautominer.LittleMaidAutoMiner;
import io.github.whubaozi.littlemaidautominer.task.AutoMiningTask;

@LittleMaidExtension
public final class AutoMinerExtension implements ILittleMaid {
    public AutoMinerExtension() {
    }

    @Override
    public void addMaidTask(TaskManager manager) {
        manager.add(new AutoMiningTask());
        LittleMaidAutoMiner.LOGGER.info("Registered Touhou Little Maid auto-mining task");
    }
}
