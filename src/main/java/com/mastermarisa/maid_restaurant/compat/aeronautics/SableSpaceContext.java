package com.mastermarisa.maid_restaurant.compat.aeronautics;

import com.mastermarisa.maid_restaurant.core.ship.RenderPose;
import com.mastermarisa.maid_restaurant.core.ship.SpaceContext;
import com.mastermarisa.maid_restaurant.core.ship.SpaceSupport;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSpace;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public final class SableSpaceContext implements SpaceContext {
    private final Entity entity;
    private final Level level;
    private final SubLevel ship;

    private SableSpaceContext(Entity entity, SubLevel ship) {
        this.entity = entity;
        this.level = entity.level();
        this.ship = ship;
    }

    public static void install() {
        SpaceSupport.install(new Provider());
    }

    @Override
    public boolean onShip() {
        return true;
    }

    @Override
    public Vec3 positionIn(BlockPos pos) {
        return this.accepts(pos, ZoneSpace.PLOT) ? this.localPosition() : this.entity.position();
    }

    @Override
    public BlockPos toWorld(BlockPos pos) {
        if (!this.accepts(pos, ZoneSpace.PLOT)) {
            return pos;
        }
        return BlockPos.containing(this.ship.logicalPose().transformPosition(pos.getCenter()));
    }

    @Override
    public boolean accepts(BlockPos pos, ZoneSpace space) {
        if (space != ZoneSpace.PLOT) {
            return true;
        }
        return Sable.HELPER.getContaining(this.level, pos) == this.ship;
    }

    @Override
    public BlockPos blockPosIn(ZoneSpace space) {
        if (space != ZoneSpace.PLOT) {
            return this.entity.blockPosition();
        }
        return BlockPos.containing(this.localPosition());
    }

    @Override
    public String describe() {
        String name = this.ship.getName();
        String uuid = this.ship.getUniqueId().toString().substring(0, 8);
        return "ship[" + uuid + (name == null ? "" : " " + name) + "]";
    }

    private Vec3 localPosition() {
        return this.ship.logicalPose().transformPositionInverse(this.entity.position());
    }

    private static @Nullable SubLevel resolveShip(Entity entity) {
        SubLevel ship = Sable.HELPER.getTrackingSubLevel(entity);
        if (ship != null) {
            return ship;
        }
        return Sable.HELPER.getLastTrackingSubLevel(entity);
    }

    private static final class Provider implements SpaceSupport.Provider {
        @Override
        public @Nullable SpaceContext resolve(Entity entity) {
            SubLevel ship = resolveShip(entity);
            return ship == null ? null : new SableSpaceContext(entity, ship);
        }

        @Override
        public ZoneSpace detectSpace(Level level, BlockPos pos) {
            return Sable.HELPER.getContaining(level, pos) != null ? ZoneSpace.PLOT : ZoneSpace.WORLD;
        }

        @Override
        public boolean isOnShip(Entity entity) {
            return resolveShip(entity) != null;
        }

        @Override
        public @Nullable RenderPose renderPose(BlockPos pos, float partialTick) {
            ClientSubLevelAccess client = Sable.HELPER.getContainingClient(pos);
            if (client == null) {
                return null;
            }
            Pose3dc pose = client.renderPose(partialTick);
            Quaternionf rotation = new Quaternionf(pose.orientation());
            float scale = (float) pose.scale().x();
            return new RenderPose() {
                @Override
                public Vec3 toWorld(Vec3 local) {
                    return pose.transformPosition(local);
                }

                @Override
                public Quaternionf rotation() {
                    return rotation;
                }

                @Override
                public float scale() {
                    return scale;
                }
            };
        }
    }
}
