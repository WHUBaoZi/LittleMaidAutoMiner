package io.github.xiaozhaoz1.littlemaidautominer.task;

import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.datafixers.util.Pair;
import io.github.xiaozhaoz1.littlemaidautominer.LittleMaidAutoMiner;
import io.github.xiaozhaoz1.littlemaidautominer.ai.FindOreBehavior;
import io.github.xiaozhaoz1.littlemaidautominer.ai.MineOreBehavior;
import io.github.xiaozhaoz1.littlemaidautominer.util.MiningTool;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class AutoMiningTask implements IMaidTask {
    public static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(LittleMaidAutoMiner.MOD_ID, "auto_mining");
    private static final ItemStack ICON = Items.IRON_PICKAXE.getDefaultInstance();

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public ItemStack getIcon() {
        return ICON;
    }

    @Override
    @Nullable
    public SoundEvent getAmbientSound(EntityMaid maid) {
        return null;
    }

    @Override
    public List<Pair<Integer, BehaviorControl<? super EntityMaid>>> createBrainTasks(EntityMaid maid) {
        return new ArrayList<>(List.of(
                Pair.of(5, new FindOreBehavior()),
                Pair.of(6, new MineOreBehavior())
        ));
    }

    @Override
    public List<Pair<String, Predicate<EntityMaid>>> getConditionDescription(EntityMaid maid) {
        return List.of(Pair.of("has_pickaxe", entity -> MiningTool.isUsablePickaxe(entity.getMainHandItem())));
    }

    @Override
    public boolean enableLookAndRandomWalk(EntityMaid maid) {
        return false;
    }

    @Override
    public String getMaidActionSummary() {
        return "Search for reachable ores and mine connected veins; requires a usable pickaxe in the main hand";
    }
}
