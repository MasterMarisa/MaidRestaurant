package com.mastermarisa.maid_restaurant.core.ship;

import com.mastermarisa.maid_restaurant.data.zone.ZoneSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class SpaceSupport {
    public interface Provider {
        @Nullable
        SpaceContext resolve(Entity entity);

        ZoneSpace detectSpace(Level level, BlockPos pos);

        default boolean isOnShip(Entity entity) {
            return this.resolve(entity) != null;
        }

        default @Nullable RenderPose renderPose(BlockPos pos, float partialTick) {
            return null;
        }
    }

    private static final Provider DEFAULT = new Provider() {
        @Override
        public @Nullable SpaceContext resolve(Entity entity) {
            return null;
        }

        @Override
        public ZoneSpace detectSpace(Level level, BlockPos pos) {
            return ZoneSpace.WORLD;
        }
    };

    private static volatile Provider provider = DEFAULT;

    private SpaceSupport() {
    }

    public static void install(@Nullable Provider newProvider) {
        provider = newProvider == null ? DEFAULT : newProvider;
    }

    public static SpaceContext of(Entity entity) {
        SpaceContext resolved = provider.resolve(entity);
        return resolved != null ? resolved : WorldSpaceContext.of(entity);
    }

    public static ZoneSpace detectSpace(Level level, BlockPos pos) {
        return provider.detectSpace(level, pos);
    }

    public static boolean isOnShip(Entity entity) {
        return provider.isOnShip(entity);
    }

    public static @Nullable RenderPose renderPose(BlockPos pos, float partialTick) {
        return provider.renderPose(pos, partialTick);
    }
}
