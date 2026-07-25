package io.github.whubaozi.littlemaidautominer.ai;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import com.google.common.collect.ImmutableMap;
import io.github.whubaozi.littlemaidautominer.config.AutoMinerConfig;
import io.github.whubaozi.littlemaidautominer.util.MiningTool;
import io.github.whubaozi.littlemaidautominer.util.MiningVisibility;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

public final class MineOreBehavior extends Behavior<EntityMaid> {
    private List<BlockPos> vein = List.of();
    private int veinIndex;
    private long nextMineTick;
    @Nullable
    private Block veinBlock;

    public MineOreBehavior() {
        super(ImmutableMap.of(InitEntities.TARGET_POS.get(), MemoryStatus.VALUE_PRESENT), 1200);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
        Brain<EntityMaid> brain = maid.getBrain();
        var target = brain.getMemory(InitEntities.TARGET_POS.get()).orElse(null);
        if (target == null) {
            return false;
        }

        BlockPos pos = target.currentBlockPosition();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Tags.Blocks.ORES)
                || !MiningTool.canHarvest(maid.getMainHandItem(), state)
                || !workAreaAllows(maid, pos)) {
            // The target can disappear before this behavior starts (player or
            // another maid mined it), or the tool/range can change. Leaving the
            // memory populated permanently blocks FindOreBehavior.
            clearTarget(maid);
            return false;
        }

        Vec3 targetPosition = target.currentPosition();
        double miningReach = AutoMinerConfig.MINING_REACH.get();
        if (maid.distanceToSqr(targetPosition) <= miningReach * miningReach
                && MiningVisibility.canSeeFromCurrentPosition(level, maid, pos)) {
            // Reaching the mining sphere is sufficient. The first block is
            // mined immediately in start(), before TLM's movement cleanup can
            // discard the shared target memory.
            return true;
        }

        Optional<WalkTarget> walkTarget = brain.getMemory(MemoryModuleType.WALK_TARGET);
        if (walkTarget.isEmpty()) {
            // Navigation ended without bringing the maid into mining range.
            clearTarget(maid);
        }
        return false;
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        BlockPos start = maid.getBrain().getMemory(InitEntities.TARGET_POS.get())
                .orElseThrow()
                .currentBlockPosition();
        BlockState startState = level.getBlockState(start);
        this.veinBlock = startState.getBlock();
        this.vein = findVein(level, maid, start, veinBlock, AutoMinerConfig.MAX_VEIN_SIZE.get());
        this.veinIndex = 0;
        this.nextMineTick = gameTime;
        mineNext(level, maid, gameTime);
    }

    @Override
    protected boolean canStillUse(ServerLevel level, EntityMaid maid, long gameTime) {
        return veinIndex < vein.size()
                && MiningTool.isUsablePickaxe(maid.getMainHandItem())
                && maid.getBrain().hasMemoryValue(InitEntities.TARGET_POS.get());
    }

    @Override
    protected void tick(ServerLevel level, EntityMaid maid, long gameTime) {
        if (gameTime < nextMineTick) {
            return;
        }

        mineNext(level, maid, gameTime);
    }

    private void mineNext(ServerLevel level, EntityMaid maid, long gameTime) {
        while (veinIndex < vein.size()) {
            BlockPos pos = vein.get(veinIndex++);
            if (mineOne(level, maid, pos)) {
                nextMineTick = gameTime + AutoMinerConfig.TICKS_PER_BLOCK.get();
                return;
            }
        }
        clearTarget(maid);
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        this.vein = List.of();
        this.veinIndex = 0;
        this.veinBlock = null;
        clearTarget(maid);
    }

    private boolean mineOne(ServerLevel level, EntityMaid maid, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        ItemStack tool = maid.getMainHandItem();
        double miningReach = AutoMinerConfig.MINING_REACH.get();
        if (state.isAir()
                || state.getBlock() != veinBlock
                || !state.is(Tags.Blocks.ORES)
                || !workAreaAllows(maid, pos)
                || maid.distanceToSqr(Vec3.atCenterOf(pos)) > miningReach * miningReach
                || !MiningVisibility.canSeeFromCurrentPosition(level, maid, pos)
                || !MiningTool.canHarvest(tool, state)
                || !maid.canDestroyBlock(pos)) {
            return false;
        }

        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        if (!maid.destroyBlock(pos, false)) {
            return false;
        }

        maid.dropResourcesToMaidInv(state, level, pos, blockEntity, maid, tool);
        tool.hurtAndBreak(1, maid, EquipmentSlot.MAINHAND);
        maid.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    private static List<BlockPos> findVein(ServerLevel level, EntityMaid maid, BlockPos start,
                                           Block targetBlock, int maxBlocks) {
        List<BlockPos> result = new ArrayList<>(Math.min(maxBlocks, 32));
        Queue<BlockPos> open = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        open.add(start.immutable());
        visited.add(start.asLong());

        while (!open.isEmpty() && result.size() < maxBlocks) {
            BlockPos current = open.remove();
            BlockState state = level.getBlockState(current);
            if (state.getBlock() != targetBlock
                    || !state.is(Tags.Blocks.ORES)
                    || !workAreaAllows(maid, current)) {
                continue;
            }
            result.add(current.immutable());

            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (visited.add(next.asLong())) {
                    open.add(next.immutable());
                }
            }
        }
        return result;
    }

    private static boolean workAreaAllows(EntityMaid maid, BlockPos pos) {
        if (maid.isHomeModeEnable()) {
            return !maid.hasRestriction() || maid.isWithinRestriction(pos);
        }
        var owner = maid.getOwner();
        return owner != null
                ? pos.closerToCenterThan(owner.position(), 8)
                : pos.closerToCenterThan(maid.position(), 8);
    }

    private static void clearTarget(EntityMaid maid) {
        maid.getBrain().eraseMemory(InitEntities.TARGET_POS.get());
        maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
    }
}
