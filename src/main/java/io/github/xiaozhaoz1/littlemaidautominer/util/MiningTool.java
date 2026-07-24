package io.github.xiaozhaoz1.littlemaidautominer.util;

import io.github.xiaozhaoz1.littlemaidautominer.config.AutoMinerConfig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;

public final class MiningTool {
    private MiningTool() {
    }

    public static boolean isPickaxe(ItemStack stack) {
        return !stack.isEmpty() && stack.canPerformAction(ItemAbilities.PICKAXE_DIG);
    }

    public static boolean isUsablePickaxe(ItemStack stack) {
        return isPickaxe(stack) && remainingDurability(stack) > AutoMinerConfig.DURABILITY_RESERVE.get();
    }

    public static boolean canHarvest(ItemStack stack, BlockState state) {
        return isUsablePickaxe(stack) && stack.isCorrectToolForDrops(state);
    }

    public static int remainingDurability(ItemStack stack) {
        if (!stack.isDamageableItem()) {
            return Integer.MAX_VALUE;
        }
        return stack.getMaxDamage() - stack.getDamageValue();
    }
}
