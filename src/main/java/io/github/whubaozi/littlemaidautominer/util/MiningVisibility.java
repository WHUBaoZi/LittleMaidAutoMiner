package io.github.whubaozi.littlemaidautominer.util;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Shared line-of-sight checks for ore selection and block breaking.
 *
 * <p>Several points just inside the target block are sampled so a partially
 * visible face remains mineable while a solid intervening block reliably
 * prevents mining.</p>
 */
public final class MiningVisibility {
    private static final double FACE_INSET = 0.01;
    private static final double[][] TARGET_SAMPLES = {
            {0.5, 0.5, 0.5},
            {FACE_INSET, 0.5, 0.5},
            {1.0 - FACE_INSET, 0.5, 0.5},
            {0.5, FACE_INSET, 0.5},
            {0.5, 1.0 - FACE_INSET, 0.5},
            {0.5, 0.5, FACE_INSET},
            {0.5, 0.5, 1.0 - FACE_INSET}
    };

    private MiningVisibility() {
    }

    public static boolean canSeeFromCurrentPosition(ServerLevel level, EntityMaid maid,
                                                    BlockPos targetPos) {
        return canSee(level, maid, maid.getEyePosition(), targetPos);
    }

    public static boolean canSeeFromStandPosition(ServerLevel level, EntityMaid maid,
                                                  BlockPos standPos, BlockPos targetPos) {
        Vec3 eyePosition = new Vec3(
                standPos.getX() + 0.5,
                standPos.getY() + maid.getEyeHeight(),
                standPos.getZ() + 0.5);
        return canSee(level, maid, eyePosition, targetPos);
    }

    private static boolean canSee(ServerLevel level, EntityMaid maid, Vec3 eyePosition,
                                  BlockPos targetPos) {
        for (double[] sample : TARGET_SAMPLES) {
            Vec3 target = new Vec3(
                    targetPos.getX() + sample[0],
                    targetPos.getY() + sample[1],
                    targetPos.getZ() + sample[2]);
            BlockHitResult hit = level.clip(new ClipContext(
                    eyePosition,
                    target,
                    ClipContext.Block.OUTLINE,
                    ClipContext.Fluid.NONE,
                    maid));
            if (hit.getBlockPos().equals(targetPos)) {
                return true;
            }
        }
        return false;
    }
}
