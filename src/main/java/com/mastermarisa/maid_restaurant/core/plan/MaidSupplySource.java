package com.mastermarisa.maid_restaurant.core.plan;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.maid.ChefScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nullable;
import java.util.*;

public final class MaidSupplySource implements ISupplySource {
    private static final int POSITION_CACHE_TICKS = 100;
    private static final Map<AbstractZone, CachedPositions> POSITION_CACHE = new WeakHashMap<>();

    private final ServerLevel level;
    private final AbstractZone zone;
    private final BlockPos center;

    @Nullable
    private List<Container> sorted;

    private MaidSupplySource(ServerLevel level, AbstractZone zone, BlockPos center) {
        this.level = level;
        this.zone = zone;
        this.center = center;
    }

    @Nullable
    public static MaidSupplySource of(ServerLevel level, EntityMaid maid) {
        AbstractZone zone = ChefScheduler.getStorageZone(maid);
        return zone == null ? null : new MaidSupplySource(level, zone, maid.blockPosition());
    }

    @Override
    public List<SupplyTarget> find(Ingredient ingredient, int want) {
        List<SupplyTarget> targets = new ArrayList<>();
        for (Container container : byDistance()) {
            if (!container.storage().isValid(level, container.pos())) continue;

            int available = container.storage().count(level, container.pos(), ingredient);
            if (available > 0) {
                targets.add(new SupplyTarget(container.pos(), Math.min(available, want)));
            }
        }
        return targets;
    }

    @Override
    @Nullable
    public SupplyTarget findFirst(Ingredient ingredient) {
        for (Container container : byDistance()) {
            if (!container.storage().isValid(level, container.pos())) continue;

            int available = container.storage().count(level, container.pos(), ingredient);
            if (available > 0) return new SupplyTarget(container.pos(), available);
        }
        return null;
    }

    private List<Container> byDistance() {
        if (sorted == null) {
            sorted = new ArrayList<>(containers());
            sorted.sort(Comparator.comparingDouble(container -> container.pos().distSqr(center)));
        }
        return sorted;
    }

    private List<Container> containers() {
        long now = level.getGameTime();
        CachedPositions cached = POSITION_CACHE.get(zone);
        if (cached != null && now < cached.expiresAt()) return cached.containers();

        List<Container> containers = new ArrayList<>();
        for (BlockPos pos : zone) {
            IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, pos);
            if (storage != null) {
                containers.add(new Container(pos.immutable(), storage));
            }
        }
        POSITION_CACHE.put(zone, new CachedPositions(now + POSITION_CACHE_TICKS, containers));
        return containers;
    }

    private record Container(BlockPos pos, IMaidStorage storage) {}

    private record CachedPositions(long expiresAt, List<Container> containers) {}
}
