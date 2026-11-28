package com.mastermarisa.maid_restaurant.core.world;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.server.level.ServerLevel;

public record WorldContext(IWorldView items, IRecipeLookup recipes) {
    public static WorldContext of(EntityMaid maid, ServerLevel level) {
        return new WorldContext(MaidWorldView.of(maid), LevelRecipeLookup.of(level));
    }
}
