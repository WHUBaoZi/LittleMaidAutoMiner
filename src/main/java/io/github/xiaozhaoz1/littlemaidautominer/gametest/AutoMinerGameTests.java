package io.github.xiaozhaoz1.littlemaidautominer.gametest;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import io.github.xiaozhaoz1.littlemaidautominer.LittleMaidAutoMiner;
import io.github.xiaozhaoz1.littlemaidautominer.task.AutoMiningTask;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(LittleMaidAutoMiner.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AutoMinerGameTests {
    private static final BlockPos MAID_POS = new BlockPos(7, 2, 7);
    private static final BlockPos FIRST_ORE = new BlockPos(11, 2, 7);
    private static final BlockPos SECOND_ORE = new BlockPos(12, 2, 7);

    private AutoMinerGameTests() {
    }

    @GameTest(template = "game_test", timeoutTicks = 300)
    public static void minesConnectedOreIntoBackpack(GameTestHelper helper) {
        var task = TaskManager.findTask(AutoMiningTask.UID).orElse(null);
        if (task == null) {
            helper.fail("Auto-mining task was not registered with Touhou Little Maid");
            return;
        }

        // Build a clear walking lane. The ore is deliberately farther than the
        // mining reach so this test must exercise target search and navigation.
        for (int x = MAID_POS.getX(); x <= FIRST_ORE.getX(); x++) {
            helper.setBlock(new BlockPos(x, 1, MAID_POS.getZ()), Blocks.STONE);
            helper.setBlock(new BlockPos(x, 2, MAID_POS.getZ()), Blocks.AIR);
            helper.setBlock(new BlockPos(x, 3, MAID_POS.getZ()), Blocks.AIR);
        }
        helper.setBlock(FIRST_ORE, Blocks.COAL_ORE);
        helper.setBlock(SECOND_ORE, Blocks.COAL_ORE);

        EntityMaid maid = helper.spawn(InitEntities.MAID.get(), MAID_POS);
        maid.setItemSlot(EquipmentSlot.MAINHAND, Items.IRON_PICKAXE.getDefaultInstance());
        maid.setSchedule(MaidSchedule.ALL);
        maid.getSchedulePos().setHomeModeEnable(maid, maid.blockPosition());
        maid.setHomeModeEnable(true);
        maid.setTask(task);

        helper.runAfterDelay(240, () -> {
            if (!helper.getBlockState(FIRST_ORE).isAir() || !helper.getBlockState(SECOND_ORE).isAir()) {
                helper.fail("The maid did not mine the connected ore vein");
                return;
            }

            int coalCount = 0;
            var inventory = maid.getAvailableInv(false);
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                var stack = inventory.getStackInSlot(slot);
                if (stack.is(Items.COAL)) {
                    coalCount += stack.getCount();
                }
            }
            if (coalCount < 2) {
                helper.fail("Expected mined coal in the maid backpack, found " + coalCount);
                return;
            }
            if (maid.getMainHandItem().getDamageValue() < 2) {
                helper.fail("The pickaxe did not lose durability");
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "game_test", timeoutTicks = 240)
    public static void minesNearbyIronWithStonePickaxe(GameTestHelper helper) {
        var task = TaskManager.findTask(AutoMiningTask.UID).orElse(null);
        if (task == null) {
            helper.fail("Auto-mining task was not registered with Touhou Little Maid");
            return;
        }

        BlockPos ironOre = new BlockPos(9, 2, 7);
        helper.setBlock(ironOre, Blocks.IRON_ORE);

        EntityMaid maid = helper.spawn(InitEntities.MAID.get(), MAID_POS);
        maid.setItemSlot(EquipmentSlot.MAINHAND, Items.STONE_PICKAXE.getDefaultInstance());
        maid.setSchedule(MaidSchedule.ALL);
        maid.getSchedulePos().setHomeModeEnable(maid, maid.blockPosition());
        maid.setHomeModeEnable(true);
        maid.setTask(task);

        // MaidCheckRateTask deliberately adds a randomized scheduling delay;
        // allow more than one scan window so the test does not depend on it.
        helper.runAfterDelay(180, () -> {
            if (!helper.getBlockState(ironOre).isAir()) {
                helper.fail("The maid ignored nearby iron ore while holding a stone pickaxe"
                        + "; maid=" + maid.blockPosition()
                        + ", target=" + maid.getBrain().getMemory(InitEntities.TARGET_POS.get())
                        + ", walk=" + maid.getBrain().getMemory(MemoryModuleType.WALK_TARGET)
                        + ", toolCorrect=" + maid.getMainHandItem()
                        .isCorrectToolForDrops(helper.getBlockState(ironOre)));
                return;
            }
            int rawIron = countItem(maid, Items.RAW_IRON);
            if (rawIron < 1) {
                helper.fail("Expected raw iron in the maid backpack, found " + rawIron);
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "game_test", timeoutTicks = 240)
    public static void recoversFromStaleOreTarget(GameTestHelper helper) {
        var task = TaskManager.findTask(AutoMiningTask.UID).orElse(null);
        if (task == null) {
            helper.fail("Auto-mining task was not registered with Touhou Little Maid");
            return;
        }

        BlockPos staleTarget = new BlockPos(8, 2, 7);
        BlockPos ironOre = new BlockPos(10, 2, 7);
        helper.setBlock(staleTarget, Blocks.AIR);
        helper.setBlock(ironOre, Blocks.IRON_ORE);

        EntityMaid maid = helper.spawn(InitEntities.MAID.get(), MAID_POS);
        maid.setItemSlot(EquipmentSlot.MAINHAND, Items.STONE_PICKAXE.getDefaultInstance());
        maid.setSchedule(MaidSchedule.ALL);
        maid.getSchedulePos().setHomeModeEnable(maid, maid.blockPosition());
        maid.setHomeModeEnable(true);
        maid.setTask(task);

        // Reproduce the intermittent lock: the old ore is already gone, but
        // TARGET_POS still contains it and there is no active navigation.
        maid.getBrain().setMemory(InitEntities.TARGET_POS.get(), new BlockPosTracker(staleTarget));
        maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);

        helper.runAfterDelay(180, () -> {
            if (!helper.getBlockState(ironOre).isAir()) {
                helper.fail("The maid did not recover after its previous ore target disappeared");
                return;
            }
            int rawIron = countItem(maid, Items.RAW_IRON);
            if (rawIron < 1) {
                helper.fail("Expected raw iron after stale-target recovery, found " + rawIron);
                return;
            }
            helper.succeed();
        });
    }

    private static int countItem(EntityMaid maid, net.minecraft.world.item.Item item) {
        int count = 0;
        var inventory = maid.getAvailableInv(false);
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            var stack = inventory.getStackInSlot(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }
}
