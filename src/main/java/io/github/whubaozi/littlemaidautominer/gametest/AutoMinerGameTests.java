package io.github.whubaozi.littlemaidautominer.gametest;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import io.github.whubaozi.littlemaidautominer.LittleMaidAutoMiner;
import io.github.whubaozi.littlemaidautominer.task.AutoMiningTask;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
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

    @GameTest(template = "game_test", timeoutTicks = 260)
    public static void ignoresSavedHomeWhenHomeModeIsDisabled(GameTestHelper helper) {
        var task = TaskManager.findTask(AutoMiningTask.UID).orElse(null);
        if (task == null) {
            helper.fail("Auto-mining task was not registered with Touhou Little Maid");
            return;
        }

        BlockPos coalOre = new BlockPos(9, 2, 7);
        helper.setBlock(coalOre, Blocks.COAL_ORE);

        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos absoluteOwnerPos = helper.absolutePos(MAID_POS);
        owner.setPos(absoluteOwnerPos.getX() + 0.5, absoluteOwnerPos.getY(),
                absoluteOwnerPos.getZ() + 0.5);

        EntityMaid maid = helper.spawn(InitEntities.MAID.get(), MAID_POS);
        maid.tame(owner);
        maid.setItemSlot(EquipmentSlot.MAINHAND, Items.STONE_PICKAXE.getDefaultInstance());
        maid.setSchedule(MaidSchedule.ALL);
        // Reproduce a maid that used Home mode earlier. The saved restriction
        // is far from the maid, but Home mode itself is now disabled.
        maid.restrictTo(helper.absolutePos(new BlockPos(1, 2, 1)), 2);
        maid.setHomeModeEnable(false);
        maid.setTask(task);

        helper.runAfterDelay(200, () -> {
            if (!helper.getBlockState(coalOre).isAir()) {
                helper.fail("The maid used its saved Home position while Home mode was disabled"
                        + "; maid=" + maid.blockPosition()
                        + ", owner=" + owner.blockPosition()
                        + ", resolvedOwner=" + maid.getOwner()
                        + ", homeMode=" + maid.isHomeModeEnable()
                        + ", savedHome=" + maid.getRestrictCenter());
                return;
            }
            int coal = countItem(maid, Items.COAL);
            if (coal < 1) {
                helper.fail("Expected coal in the maid backpack, found " + coal);
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "game_test", timeoutTicks = 260)
    public static void minesSuspendedOreFromDiagonalStandPosition(GameTestHelper helper) {
        var task = TaskManager.findTask(AutoMiningTask.UID).orElse(null);
        if (task == null) {
            helper.fail("Auto-mining task was not registered with Touhou Little Maid");
            return;
        }

        BlockPos suspendedCoal = new BlockPos(9, 3, 7);
        for (int x = 7; x <= 10; x++) {
            helper.setBlock(new BlockPos(x, 1, 7), Blocks.STONE);
            helper.setBlock(new BlockPos(x, 2, 7), Blocks.AIR);
        }
        helper.setBlock(new BlockPos(9, 2, 7), Blocks.AIR);
        helper.setBlock(suspendedCoal, Blocks.COAL_ORE);

        EntityMaid maid = helper.spawn(InitEntities.MAID.get(), MAID_POS);
        maid.setItemSlot(EquipmentSlot.MAINHAND, Items.STONE_PICKAXE.getDefaultInstance());
        maid.setSchedule(MaidSchedule.ALL);
        maid.getSchedulePos().setHomeModeEnable(maid, maid.blockPosition());
        maid.setHomeModeEnable(true);
        maid.setTask(task);

        helper.runAfterDelay(200, () -> {
            if (!helper.getBlockState(suspendedCoal).isAir()) {
                helper.fail("The maid ignored suspended ore that was reachable from a diagonal lower position");
                return;
            }
            if (countItem(maid, Items.COAL) < 1) {
                helper.fail("Expected suspended coal in the maid backpack");
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "game_test", timeoutTicks = 280)
    public static void minesOreWithTwoAirBlocksBelow(GameTestHelper helper) {
        var task = TaskManager.findTask(AutoMiningTask.UID).orElse(null);
        if (task == null) {
            helper.fail("Auto-mining task was not registered with Touhou Little Maid");
            return;
        }

        BlockPos suspendedCoal = new BlockPos(9, 4, 7);
        for (int x = 7; x <= 10; x++) {
            helper.setBlock(new BlockPos(x, 1, 7), Blocks.STONE);
            helper.setBlock(new BlockPos(x, 2, 7), Blocks.AIR);
            helper.setBlock(new BlockPos(x, 3, 7), Blocks.AIR);
        }
        helper.setBlock(suspendedCoal, Blocks.COAL_ORE);

        EntityMaid maid = helper.spawn(InitEntities.MAID.get(), MAID_POS);
        maid.setItemSlot(EquipmentSlot.MAINHAND, Items.STONE_PICKAXE.getDefaultInstance());
        maid.setSchedule(MaidSchedule.ALL);
        maid.getSchedulePos().setHomeModeEnable(maid, maid.blockPosition());
        maid.setHomeModeEnable(true);
        maid.setTask(task);

        helper.runAfterDelay(220, () -> {
            if (!helper.getBlockState(suspendedCoal).isAir()) {
                helper.fail("The maid ignored ore with two air blocks below it"
                        + "; maid=" + maid.blockPosition()
                        + ", ore=" + helper.absolutePos(suspendedCoal)
                        + ", state=" + helper.getBlockState(suspendedCoal)
                        + ", oreTag=" + helper.getBlockState(suspendedCoal)
                        .is(net.neoforged.neoforge.common.Tags.Blocks.ORES)
                        + ", home=" + maid.getRestrictCenter()
                        + ", radius=" + maid.getRestrictRadius()
                        + ", target=" + maid.getBrain().getMemory(InitEntities.TARGET_POS.get())
                        + ", walk=" + maid.getBrain().getMemory(MemoryModuleType.WALK_TARGET));
                return;
            }
            if (countItem(maid, Items.COAL) < 1) {
                helper.fail("Expected high suspended coal in the maid backpack");
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "game_test", timeoutTicks = 300)
    public static void minesOreThreeBlocksAboveMaid(GameTestHelper helper) {
        var task = TaskManager.findTask(AutoMiningTask.UID).orElse(null);
        if (task == null) {
            helper.fail("Auto-mining task was not registered with Touhou Little Maid");
            return;
        }

        BlockPos highCoal = new BlockPos(9, 5, 7);
        for (int x = 7; x <= 10; x++) {
            helper.setBlock(new BlockPos(x, 1, 7), Blocks.STONE);
            helper.setBlock(new BlockPos(x, 2, 7), Blocks.AIR);
            helper.setBlock(new BlockPos(x, 3, 7), Blocks.AIR);
            helper.setBlock(new BlockPos(x, 4, 7), Blocks.AIR);
        }
        helper.setBlock(highCoal, Blocks.COAL_ORE);

        EntityMaid maid = helper.spawn(InitEntities.MAID.get(), MAID_POS);
        maid.setItemSlot(EquipmentSlot.MAINHAND, Items.STONE_PICKAXE.getDefaultInstance());
        maid.setSchedule(MaidSchedule.ALL);
        maid.getSchedulePos().setHomeModeEnable(maid, maid.blockPosition());
        maid.setHomeModeEnable(true);
        maid.setTask(task);

        helper.runAfterDelay(240, () -> {
            if (!helper.getBlockState(highCoal).isAir()) {
                helper.fail("The maid ignored ore three blocks above its feet"
                        + "; maid=" + maid.blockPosition()
                        + ", ore=" + helper.absolutePos(highCoal)
                        + ", target=" + maid.getBrain().getMemory(InitEntities.TARGET_POS.get())
                        + ", walk=" + maid.getBrain().getMemory(MemoryModuleType.WALK_TARGET));
                return;
            }
            if (countItem(maid, Items.COAL) < 1) {
                helper.fail("Expected three-block-high coal in the maid backpack");
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "game_test", timeoutTicks = 240)
    public static void doesNotMineOreThroughSolidBlocks(GameTestHelper helper) {
        var task = TaskManager.findTask(AutoMiningTask.UID).orElse(null);
        if (task == null) {
            helper.fail("Auto-mining task was not registered with Touhou Little Maid");
            return;
        }

        BlockPos enclosedCoal = new BlockPos(9, 2, 7);
        helper.setBlock(enclosedCoal, Blocks.COAL_ORE);
        helper.setBlock(enclosedCoal.west(), Blocks.STONE);
        helper.setBlock(enclosedCoal.east(), Blocks.STONE);
        helper.setBlock(enclosedCoal.north(), Blocks.STONE);
        helper.setBlock(enclosedCoal.south(), Blocks.STONE);
        helper.setBlock(enclosedCoal.below(), Blocks.STONE);
        helper.setBlock(enclosedCoal.above(), Blocks.STONE);

        EntityMaid maid = helper.spawn(InitEntities.MAID.get(), MAID_POS);
        maid.setItemSlot(EquipmentSlot.MAINHAND, Items.STONE_PICKAXE.getDefaultInstance());
        maid.setSchedule(MaidSchedule.ALL);
        maid.getSchedulePos().setHomeModeEnable(maid, maid.blockPosition());
        maid.setHomeModeEnable(true);
        maid.setTask(task);

        // Also inject the hidden ore as a stale target to verify the final
        // breaking stage does not trust target memory without checking sight.
        maid.getBrain().setMemory(
                InitEntities.TARGET_POS.get(), new BlockPosTracker(enclosedCoal));

        helper.runAfterDelay(180, () -> {
            if (!helper.getBlockState(enclosedCoal).is(Blocks.COAL_ORE)) {
                helper.fail("The maid mined a fully enclosed ore through solid blocks");
                return;
            }
            if (countItem(maid, Items.COAL) > 0) {
                helper.fail("The maid received drops from an enclosed ore");
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "game_test", timeoutTicks = 300)
    public static void findsExposedOreAroundReachableCorner(GameTestHelper helper) {
        var task = TaskManager.findTask(AutoMiningTask.UID).orElse(null);
        if (task == null) {
            helper.fail("Auto-mining task was not registered with Touhou Little Maid");
            return;
        }

        BlockPos cornerCoal = new BlockPos(10, 2, 9);

        // An L-shaped stone wall blocks every direct ray from the maid to the
        // ore, while the open floor lets her navigate around its end.
        for (int x = 7; x <= 10; x++) {
            for (int z = 7; z <= 10; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
                helper.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
            }
        }
        helper.setBlock(new BlockPos(9, 2, 7), Blocks.STONE);
        helper.setBlock(new BlockPos(9, 3, 7), Blocks.STONE);
        helper.setBlock(new BlockPos(9, 2, 8), Blocks.STONE);
        helper.setBlock(new BlockPos(9, 3, 8), Blocks.STONE);
        helper.setBlock(cornerCoal, Blocks.COAL_ORE);

        EntityMaid maid = helper.spawn(InitEntities.MAID.get(), MAID_POS);
        maid.setItemSlot(EquipmentSlot.MAINHAND, Items.STONE_PICKAXE.getDefaultInstance());
        maid.setSchedule(MaidSchedule.ALL);
        maid.getSchedulePos().setHomeModeEnable(maid, maid.blockPosition());
        maid.setHomeModeEnable(true);
        maid.setTask(task);

        helper.runAfterDelay(240, () -> {
            if (!helper.getBlockState(cornerCoal).isAir()) {
                helper.fail("The maid did not navigate around a reachable corner to exposed ore"
                        + "; maid=" + maid.blockPosition()
                        + ", target=" + maid.getBrain().getMemory(InitEntities.TARGET_POS.get())
                        + ", walk=" + maid.getBrain().getMemory(MemoryModuleType.WALK_TARGET));
                return;
            }
            if (countItem(maid, Items.COAL) < 1) {
                helper.fail("Expected coal mined from around the reachable corner");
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
