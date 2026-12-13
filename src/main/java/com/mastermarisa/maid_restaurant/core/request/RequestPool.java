package com.mastermarisa.maid_restaurant.core.request;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraftforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

public class RequestPool<T extends INBTSerializable<CompoundTag>> {
    private final Function<CompoundTag, T> deserializer;
    private final List<Entry> entries = new ArrayList<>();

    public RequestPool(Function<CompoundTag, T> deserializer) {
        this.deserializer = deserializer;
    }

    public void enqueue(T request, UUID id) {
        entries.add(new Entry(request, id));
    }

    @Nullable
    public T claim(EntityMaid maid) {
        UUID id = maid.getUUID();
        for (Entry e : entries) {
            if (id.equals(e.owner)) return e.request;
        }
        for (Entry e : entries) {
            if (e.owner == null) {
                e.owner = id;
                return e.request;
            }
        }
        return null;
    }

    @Nullable
    public T getClaimed(EntityMaid maid) {
        UUID id = maid.getUUID();
        for (Entry e : entries) {
            if (id.equals(e.owner)) return e.request;
        }
        return null;
    }

    public boolean release(EntityMaid maid) {
        UUID id = maid.getUUID();
        for (Entry e : entries) {
            if (id.equals(e.owner)) {
                e.owner = null;
                return true;
            }
        }
        return false;
    }

    @Nullable
    public T submit(EntityMaid maid) {
        UUID id = maid.getUUID();
        Iterator<Entry> it = entries.iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            if (id.equals(e.owner)) {
                it.remove();
                return e.request;
            }
        }
        return null;
    }

    public void clear() {
        entries.clear();
    }

    public boolean remove(UUID id) {
        Iterator<Entry> it = entries.iterator();
        while (it.hasNext()) {
            if (id.equals(it.next().id)) {
                it.remove();
                return true;
            }
        }
        return false;
    }

    public List<Entry> getEntries() {
        return entries;
    }

    public boolean cleanup(BiPredicate<T, UUID> isOwnerValid, Predicate<T> isRequestValid) {
        boolean changed = false;
        Iterator<Entry> it = entries.iterator();
        while (it.hasNext()) {
            Entry e = it.next();

            if (!isRequestValid.test(e.request)) {
                it.remove();
                changed = true;
                continue;
            }

            if (e.owner == null) continue;
            if (!isOwnerValid.test(e.request, e.owner)) {
                e.owner = null;
                changed = true;
            }
        }
        return changed;
    }

    public boolean isEmpty() { return entries.isEmpty(); }

    public ListTag save() {
        ListTag list = new ListTag();
        for (Entry e : entries) {
            list.add(e.serializeNBT());
        }
        return list;
    }

    public void load(ListTag list) {
        entries.clear();
        for (int i = 0; i < list.size(); i++) {
            Entry entry = entryFromNBT(list.getCompound(i));
            if (entry != null) {
                entries.add(entry);
            }
        }
    }

    @Nullable
    private Entry entryFromNBT(CompoundTag tag) {
        T request;
        try {
            request = deserializer.apply(tag.getCompound("request"));
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            MaidRestaurant.LOGGER.warn("Dropping an unreadable request from the saved data: {}", throwable.toString());
            return null;
        }
        if (request == null) {
            return null;
        }
        Entry entry = new Entry();
        entry.id = tag.hasUUID("id") ? tag.getUUID("id") : UUID.randomUUID();
        entry.request = request;
        if (tag.contains("owner")) {
            entry.owner = tag.getUUID("owner");
        }
        return entry;
    }

    public class Entry {
        private UUID id;
        private T request;
        @Nullable
        private UUID owner;

        Entry() {}
        Entry(T request, UUID id) {
            this.id = id;
            this.request = request;
        }

        public UUID getId() {
            return this.id;
        }

        public T getRequest() {
            return this.request;
        }

        @Nullable
        public UUID getOwner() {
            return this.owner;
        }

        public CompoundTag serializeNBT() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("id", this.id);
            tag.put("request", request.serializeNBT());
            if (owner != null) {
                tag.putUUID("owner", owner);
            }
            return tag;
        }
    }
}
