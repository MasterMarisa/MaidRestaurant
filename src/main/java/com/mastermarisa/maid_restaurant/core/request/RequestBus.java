package com.mastermarisa.maid_restaurant.core.request;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.uitls.TagSerializable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public abstract class RequestBus<T extends TagSerializable> extends SavedData {
    protected final Map<RestaurantKey, RequestPool<T>> pools = new ConcurrentHashMap<>();
    private final Function<CompoundTag, T> deserializer;

    protected RequestBus(Function<CompoundTag, T> deserializer) {
        this.deserializer = deserializer;
    }

    @Nullable
    public RequestPool<T> pool(RestaurantKey restaurant) {
        return pools.get(restaurant);
    }

    public void enqueue(RestaurantKey restaurant, T request) {
        pools.computeIfAbsent(restaurant, k -> new RequestPool<>(deserializer)).enqueue(request);
        setDirty();
    }

    public void enqueue(RestaurantKey restaurant, T request, UUID id) {
        pools.computeIfAbsent(restaurant, k -> new RequestPool<>(deserializer)).enqueue(request, id);
        setDirty();
    }

    @Nullable
    public T claim(RestaurantKey restaurant, EntityMaid maid) {
        RequestPool<T> pool = pool(restaurant);
        if (pool == null) return null;
        T result = pool.claim(maid);
        if (result != null) setDirty();
        return result;
    }

    @Nullable
    public T getClaimed(RestaurantKey restaurant, EntityMaid maid) {
        RequestPool<T> pool = pool(restaurant);
        if (pool == null) return null;
        return pool.getClaimed(maid);
    }

    public boolean release(RestaurantKey restaurant, EntityMaid maid) {
        RequestPool<T> pool = pool(restaurant);
        if (pool == null) return false;
        return pool.release(maid);
    }

    @Nullable
    public T submit(RestaurantKey restaurant, EntityMaid maid) {
        RequestPool<T> pool = pool(restaurant);
        if (pool == null) return null;
        T result = pool.submit(maid);
        if (result != null) setDirty();
        return result;
    }

    public void clear(RestaurantKey restaurant) {
        RequestPool<T> pool = pool(restaurant);
        if (pool == null) return;
        pool.clear();
        setDirty();
    }

    public boolean cancel(RestaurantKey restaurant, UUID id) {
        RequestPool<T> pool = pool(restaurant);
        if (pool == null) return false;
        boolean removed = pool.remove(id);
        if (removed) setDirty();
        return removed;
    }

    protected abstract boolean isOwnerValid(ServerLevel level, RestaurantKey restaurant,
                                            T request, UUID owner);

    protected abstract boolean isRequestValid(ServerLevel level, RestaurantKey restaurant, T request);

    public void cleanup(ServerLevel level) {
        boolean changed = false;
        for (var e : pools.entrySet()) {
            RestaurantKey restaurant = e.getKey();
            RequestPool<T> pool = e.getValue();
            boolean poolChanged = pool.cleanup(
                    (t, u) -> isOwnerValid(level, restaurant, t, u),
                    t -> isRequestValid(level, restaurant, t)
            );
            if (poolChanged) changed = true;
        }
        if (changed) setDirty();
    }

    public abstract void unload(ServerLevel level);

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag poolTag = new ListTag();
        for (var e : pools.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            CompoundTag entryTag = new CompoundTag();
            entryTag.put("restaurant", e.getKey().toTag());
            entryTag.put("entry_list", e.getValue().save());
            poolTag.add(entryTag);
        }
        tag.put("pool", poolTag);
        return tag;
    }

    protected void load(CompoundTag tag) {
        if (!tag.contains("pool")) return;
        ListTag poolTag = tag.getList("pool", Tag.TAG_COMPOUND);
        for (int i = 0; i < poolTag.size(); i++) {
            CompoundTag entryTag = poolTag.getCompound(i);
            RestaurantKey restaurant = RestaurantKey.fromTag(entryTag.getCompound("restaurant"));
            if (restaurant.isEmpty()) continue;
            RequestPool<T> pool = new RequestPool<>(deserializer);
            pool.load(entryTag.getList("entry_list", Tag.TAG_COMPOUND));
            pools.put(restaurant, pool);
        }
    }
}
