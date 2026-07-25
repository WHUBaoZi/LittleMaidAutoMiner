package io.github.whubaozi.littlemaidautominer.ai;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidCheckRateTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.MaidPathFindingBFS;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import com.google.common.collect.ImmutableMap;
import io.github.whubaozi.littlemaidautominer.config.AutoMinerConfig;
import io.github.whubaozi.littlemaidautominer.util.MiningTool;
import io.github.whubaozi.littlemaidautominer.util.MiningVisibility;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Finds an ore and a separate, reachable block where the maid can stand.
 *
 * <p>The ore itself is solid and must never be used as the navigation
 * destination. TARGET_POS stores the ore while WALK_TARGET points at the
 * adjacent stand position.</p>
 */
public final class FindOreBehavior extends MaidCheckRateTask {
    public FindOreBehavior() {
        super(ImmutableMap.of(
                MemoryModuleType.WALK_TARGET, MemoryStatus.VALUE_ABSENT,
                InitEntities.TARGET_POS.get(), MemoryStatus.VALUE_ABSENT
        ));
        setMaxCheckRate(AutoMinerConfig.SCAN_INTERVAL_TICKS.get());
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        if (!MiningTool.isUsablePickaxe(maid.getMainHandItem())) {
            return;
        }

        int radius = horizontalSearchRange(maid);
        int verticalRange = AutoMinerConfig.VERTICAL_SEARCH_RANGE.get();
        double miningReach = AutoMinerConfig.MINING_REACH.get();
        List<BlockPos> standOffsets = createStandOffsets(miningReach);
        BlockPos center = usesHomeRestriction(maid) ? maid.getRestrictCenter() : maid.blockPosition();
        MaidPathFindingBFS reachable = new MaidPathFindingBFS(
                maid.getNavigation().getNodeEvaluator(), level, maid, center,
                radius, verticalRange + 2);

        try {
            SearchResult result = findNearestReachableOre(
                    level, maid, reachable, center, radius, verticalRange, standOffsets);
            if (result == null) {
                return;
            }

            // The core movement behavior follows WALK_TARGET to an air block.
            BehaviorUtils.setWalkAndLookTargetMemories(
                    maid, result.standPos(), (float) AutoMinerConfig.MOVEMENT_SPEED.getAsDouble(), 0);
            // Mining behavior reads the actual ore from TLM's custom target memory.
            maid.getBrain().setMemory(
                    InitEntities.TARGET_POS.get(), new BlockPosTracker(result.orePos()));
            setNextCheckTickCount(5);
        } finally {
            reachable.finish();
        }
    }

    private static SearchResult findNearestReachableOre(ServerLevel level, EntityMaid maid,
                                                         MaidPathFindingBFS reachable,
                                                         BlockPos center, int radius,
                                                         int verticalRange,
                                                         List<BlockPos> standOffsets) {
        BlockPos.MutableBlockPos orePos = new BlockPos.MutableBlockPos();

        // Horizontal shells keep the first valid result close to the search center.
        for (int distance = 0; distance <= radius; distance++) {
            for (int yStep = 0; yStep <= verticalRange * 2; yStep++) {
                int y = alternatingOffset(yStep);
                for (int x = -distance; x <= distance; x++) {
                    SearchResult result = checkOreAt(level, maid, reachable,
                            orePos.set(center.getX() + x, center.getY() + y, center.getZ() - distance),
                            standOffsets);
                    if (result != null) {
                        return result;
                    }
                    if (distance != 0) {
                        result = checkOreAt(level, maid, reachable,
                                orePos.set(center.getX() + x, center.getY() + y, center.getZ() + distance),
                                standOffsets);
                        if (result != null) {
                            return result;
                        }
                    }
                }
                for (int z = -distance + 1; z < distance; z++) {
                    SearchResult result = checkOreAt(level, maid, reachable,
                            orePos.set(center.getX() - distance, center.getY() + y, center.getZ() + z),
                            standOffsets);
                    if (result != null) {
                        return result;
                    }
                    if (distance != 0) {
                        result = checkOreAt(level, maid, reachable,
                                orePos.set(center.getX() + distance, center.getY() + y, center.getZ() + z),
                                standOffsets);
                        if (result != null) {
                            return result;
                        }
                    }
                }
            }
        }
        return null;
    }

    private static int alternatingOffset(int step) {
        if (step == 0) {
            return 0;
        }
        int magnitude = (step + 1) / 2;
        return (step & 1) == 1 ? -magnitude : magnitude;
    }

    private static SearchResult checkOreAt(ServerLevel level, EntityMaid maid,
                                            MaidPathFindingBFS reachable, BlockPos orePos,
                                            List<BlockPos> standOffsets) {
        BlockState state = level.getBlockState(orePos);
        if (!state.is(Tags.Blocks.ORES)
                || !MiningTool.canHarvest(maid.getMainHandItem(), state)
                || !homeRestrictionAllows(maid, orePos)) {
            return null;
        }

        for (BlockPos offset : standOffsets) {
            BlockPos standPos = orePos.offset(offset);
            if (canStandAt(level, maid, standPos)
                    && ownerAllowsWorkAt(maid, standPos)
                    // The ore may be around a cave corner, but it must be
                    // visible from a grounded position the maid can actually
                    // navigate to. Fully enclosed ores have no such position.
                    && MiningVisibility.canSeeFromStandPosition(level, maid, standPos, orePos)
                    && reachable.canPathReach(standPos)) {
                return new SearchResult(orePos.immutable(), standPos.immutable());
            }
        }
        return null;
    }

    private static boolean canStandAt(ServerLevel level, EntityMaid maid, BlockPos pos) {
        BlockState feet = level.getBlockState(pos);
        BlockState head = level.getBlockState(pos.above());
        BlockPos supportPos = pos.below();
        BlockState support = level.getBlockState(supportPos);
        CollisionContext context = CollisionContext.of(maid);
        return feet.getCollisionShape(level, pos, context).isEmpty()
                && head.getCollisionShape(level, pos.above(), context).isEmpty()
                // Path probing can report a nearby floating air block as
                // reachable. Require an actual walkable top surface so the
                // maid chooses the grounded position below elevated ores.
                && support.isFaceSturdy(level, supportPos, Direction.UP);
    }

    private static boolean ownerAllowsWorkAt(EntityMaid maid, BlockPos standPos) {
        if (maid.isHomeModeEnable()) {
            return true;
        }
        var owner = maid.getOwner();
        return owner != null
                ? standPos.closerToCenterThan(owner.position(), 8)
                : standPos.closerToCenterThan(maid.position(), 8);
    }

    private static int horizontalSearchRange(EntityMaid maid) {
        int configured = AutoMinerConfig.SEARCH_RADIUS.get();
        if (usesHomeRestriction(maid)) {
            return Math.max(1, Math.min(configured, (int) maid.getRestrictRadius()));
        }
        return configured;
    }

    private static boolean usesHomeRestriction(EntityMaid maid) {
        return maid.isHomeModeEnable() && maid.hasRestriction();
    }

    private static boolean homeRestrictionAllows(EntityMaid maid, BlockPos pos) {
        return !usesHomeRestriction(maid) || maid.isWithinRestriction(pos);
    }

    private static List<BlockPos> createStandOffsets(double miningReach) {
        List<BlockPos> offsets = new ArrayList<>();
        int limit = (int) Math.ceil(miningReach);
        double reachSqr = miningReach * miningReach;
        for (int y = -limit; y <= limit; y++) {
            for (int x = -limit; x <= limit; x++) {
                for (int z = -limit; z <= limit; z++) {
                    // The stand position represents the maid's feet while the
                    // ore target is measured at the block center.
                    double verticalDistance = 0.5 - y;
                    double distanceSqr = x * x + verticalDistance * verticalDistance + z * z;
                    if (distanceSqr <= reachSqr) {
                        offsets.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        offsets.sort(Comparator.comparingDouble(pos -> {
            double verticalDistance = 0.5 - pos.getY();
            return pos.getX() * pos.getX()
                    + verticalDistance * verticalDistance
                    + pos.getZ() * pos.getZ();
        }));
        return List.copyOf(offsets);
    }

    private record SearchResult(BlockPos orePos, BlockPos standPos) {
    }
}
