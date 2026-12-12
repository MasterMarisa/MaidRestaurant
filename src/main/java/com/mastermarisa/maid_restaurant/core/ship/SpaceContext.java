package com.mastermarisa.maid_restaurant.core.ship;

import com.mastermarisa.maid_restaurant.data.zone.ZoneSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public interface SpaceContext {
    boolean onShip();

    Vec3 positionIn(BlockPos pos);

    BlockPos toWorld(BlockPos pos);

    boolean accepts(BlockPos pos, ZoneSpace space);

    BlockPos blockPosIn(ZoneSpace space);

    String describe();
}