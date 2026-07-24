package io.github.xiaozhaoz1.littlemaidautominer.compat;

import com.github.tartaricacid.touhoulittlemaid.api.ILittleMaid;
import com.github.tartaricacid.touhoulittlemaid.api.LittleMaidExtension;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import io.github.xiaozhaoz1.littlemaidautominer.LittleMaidAutoMiner;
import io.github.xiaozhaoz1.littlemaidautominer.task.AutoMiningTask;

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
