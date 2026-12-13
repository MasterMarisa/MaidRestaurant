package com.mastermarisa.maid_restaurant.core.request;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;

public abstract class RequestBus<T extends INBTSerializable<CompoundTag>> extends SavedData {
    private static final String TAG_POOL = "pool";
    private static final String TAG_RESTAURANT = "restaurant";
    private static final String TAG_ENTRY_LIST = "entry_list";
    private static final UUID NO_RESTAURANT = new UUID(0, 0);

    protected final Map<UUID, RequestPool<T>> pools = new ConcurrentHashMap<>();
    private final Function<CompoundTag, T> deserializer;
    @Nullable
    private ServerLevel level;

    protected RequestBus(Function<CompoundTag, T> deserializer) {
        this.deserializer = deserializer;
    }

    void bind(ServerLevel level) {
        this.level = level;
    }

    private void notifyChanged(UUID restaurant) {
        setDirty();
        if (this.level != null) {
            MinecraftForge.EVENT_BUS.post(new RestaurantOrdersChangedEvent(this.level, restaurant));
        }
    }

    @Nullable
    public RequestPool<T> pool(UUID restaurant) {
        return pools.get(restaurant);
    }

    public void enqueue(UUID restaurant, T request, UUID id) {
        if (restaurant == null || restaurant.equals(NO_RESTAURANT)) {
            return;
        }
        pools.computeIfAbsent(restaurant, k -> new RequestPool<>(deserializer)).enqueue(request, id);
        notifyChanged(restaurant);
    }

    @Nullable
    public T claim(UUID restaurant, EntityMaid maid) {
        RequestPool<T> pool = pool(restaurant);
        if (pool == null) return null;
        boolean alreadyClaimed = pool.getClaimed(maid) != null;
        T result = pool.claim(maid);
        if (result != null && !alreadyClaimed) notifyChanged(restaurant);
        return result;
    }

    @Nullable
    public T getClaimed(UUID restaurant, EntityMaid maid) {
        RequestPool<T> pool = pool(restaurant);
        if (pool == null) return null;
        return pool.getClaimed(maid);
    }

    public boolean release(UUID restaurant, EntityMaid maid) {
        RequestPool<T> pool = pool(restaurant);
        if (pool == null) return false;
        boolean released = pool.release(maid);
        if (released) notifyChanged(restaurant);
        return released;
    }

    /** 仅修改启动行为时认领的同一个请求，避免取消后的回调写入下一单。 */
    public boolean updateClaimed(UUID restaurant, EntityMaid maid, T expected, Consumer<T> update) {
        if (expected == null || getClaimed(restaurant, maid) != expected) return false;
        update.accept(expected);
        notifyChanged(restaurant);
        return true;
    }

    @Nullable
    public T submit(UUID restaurant, EntityMaid maid) {
        RequestPool<T> pool = pool(restaurant);
        if (pool == null) return null;
        T result = pool.submit(maid);
        if (result != null) notifyChanged(restaurant);
        return result;
    }

    public void clear(UUID restaurant) {
        RequestPool<T> pool = pool(restaurant);
        if (pool == null) return;
        pool.clear();
        notifyChanged(restaurant);
    }

    public boolean cancel(UUID restaurant, UUID id) {
        RequestPool<T> pool = pool(restaurant);
        if (pool == null) return false;
        boolean removed = pool.remove(id);
        if (removed) notifyChanged(restaurant);
        return removed;
    }

    protected abstract boolean isOwnerValid(ServerLevel level, UUID restaurant,
                                            T request, UUID owner);

    protected abstract boolean isRequestValid(ServerLevel level, UUID restaurant, T request);

    public void cleanup(ServerLevel level) {
        for (var e : pools.entrySet()) {
            UUID restaurant = e.getKey();
            boolean poolChanged = e.getValue().cleanup(
                    (t, u) -> isOwnerValid(level, restaurant, t, u),
                    t -> isRequestValid(level, restaurant, t)
            );
            if (poolChanged) {
                notifyChanged(restaurant);
            }
        }
    }

    public abstract void unload(ServerLevel level);

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag poolTag = new ListTag();
        for (var e : pools.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            CompoundTag entryTag = new CompoundTag();
            entryTag.putUUID(TAG_RESTAURANT, e.getKey());
            entryTag.put(TAG_ENTRY_LIST, e.getValue().save());
            poolTag.add(entryTag);
        }
        tag.put(TAG_POOL, poolTag);
        return tag;
    }

    protected void load(CompoundTag tag) {
        if (!tag.contains(TAG_POOL)) return;
        ListTag poolTag = tag.getList(TAG_POOL, Tag.TAG_COMPOUND);
        for (int i = 0; i < poolTag.size(); i++) {
            CompoundTag entryTag = poolTag.getCompound(i);
            if (!entryTag.hasUUID(TAG_RESTAURANT)) continue;
            UUID restaurant = entryTag.getUUID(TAG_RESTAURANT);
            RequestPool<T> pool = new RequestPool<>(deserializer);
            pool.load(entryTag.getList(TAG_ENTRY_LIST, Tag.TAG_COMPOUND));
            pools.put(restaurant, pool);
        }
    }
}
