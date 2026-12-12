package com.mastermarisa.maid_restaurant.utils;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.core.ship.SpaceContext;
import com.mastermarisa.maid_restaurant.core.ship.SpaceSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class PosUtil {
    public static final double VERTICAL_TOLERANCE = 4.0;

    public static double distSqrHorizontal(EntityMaid maid, BlockPos pos) {
        return distSqrHorizontal(SpaceSupport.of(maid).positionIn(pos), pos);
    }

    private static double distSqrHorizontal(Vec3 self, BlockPos pos) {
        double dx = self.x - (pos.getX() + 0.5);
        double dz = self.z - (pos.getZ() + 0.5);
        return dx * dx + dz * dz;
    }

    public static boolean isCloseEnough(EntityMaid maid, BlockPos pos, double distSqr) {
        Vec3 self = SpaceSupport.of(maid).positionIn(pos);
        return distSqrHorizontal(self, pos) <= distSqr
                && Math.abs(self.y - pos.getY()) <= VERTICAL_TOLERANCE;
    }

    public static boolean isVerticallyClose(EntityMaid maid, BlockPos pos) {
        return Math.abs(SpaceSupport.of(maid).positionIn(pos).y - pos.getY()) <= VERTICAL_TOLERANCE;
    }

    protected static boolean isEmptyBlockPos(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(
                level,
                pos,
                CollisionContext.empty()
        ).isEmpty();
    }

    public static boolean isSafePos(Level level, BlockPos pos) {
        return isEmptyBlockPos(level, pos)
                && isEmptyBlockPos(level, pos.above())
                && !isEmptyBlockPos(level, pos.below());
    }

    public static boolean findHorizontal(BlockPos pos, Predicate<BlockPos> predicate, List<BlockPos> results) {
        int preSize = results.size();
        if (predicate.test(pos)) results.add(pos);
        if (predicate.test(pos.north())) results.add(pos.north());
        if (predicate.test(pos.east())) results.add(pos.east());
        if (predicate.test(pos.south())) results.add(pos.south());
        if (predicate.test(pos.west())) results.add(pos.west());
        return results.size() > preSize;
    }

    @Nullable
    public static BlockPos findNearestSafePosHorizontal(Level level, EntityMaid maid, BlockPos pos) {
        List<BlockPos> results = new ArrayList<>();
        if (!findHorizontal(pos, p -> isSafePos(level, p), results)) {
            return null;
        }

        SpaceContext space = SpaceSupport.of(maid);
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (var blockPos : results) {
            double dist = distSqrHorizontal(space.positionIn(blockPos), blockPos);
            if (dist < bestDist) {
                best = blockPos;
                bestDist = dist;
            }
        }

        return best;
    }

    public static BlockPos findSafeWalkPos(Level level, EntityMaid maid, BlockPos target) {
        BlockPos walkPos = findNearestSafePosHorizontal(level, maid, target);
        if (walkPos == null) walkPos = findNearestSafePosHorizontal(level, maid, target.below());
        if (walkPos == null) walkPos = findNearestSafePosHorizontal(level, maid, target.above());
        if (walkPos == null) walkPos = target.below();
        return walkPos;
    }

    public static Direction getHorizontalDirection(double x, double z) {
        double angle = Math.atan2(z, x) * (180 / Math.PI);

        if (angle < -135 || angle >= 135) return Direction.WEST;
        if (angle < -45) return Direction.NORTH;
        if (angle < 45) return Direction.EAST;
        return Direction.SOUTH;
    }
}
