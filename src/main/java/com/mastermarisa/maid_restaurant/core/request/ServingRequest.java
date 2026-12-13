package com.mastermarisa.maid_restaurant.core.request;

import com.google.gson.JsonElement;
import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import com.mastermarisa.maid_restaurant.utils.CodecUtil;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ServingRequest implements INBTSerializable<CompoundTag> {
    private static final String TAG_ID = "id";
    private static final String TAG_SOURCE = "source";
    private static final String TAG_DISH = "dish";
    private static final String TAG_COUNT = "count";
    private static final String TAG_SOURCES = "sources";
    private static final String TAG_TARGETS = "targets";

    private static final String TAG_RETRY_AT = "retry_at";
    private static final String TAG_FAILURES = "failures";
    private static final String TAG_RETURN_POS = "return_pos";
    private static final String TAG_CARRIER = "carrier";
    private static final int RETRY_INTERVAL = 100;
    private static final int MAX_RETRIES = 1200 / RETRY_INTERVAL;

    private long retryAt;
    private int failures;
    @Nullable
    private BlockPos returnPos;
    @Nullable
    private UUID carrier;

    public UUID id;
    @Nullable
    public UUID source;
    public Ingredient dish;
    public int count;
    public List<Source> sources;
    public List<Target> targets;

    public ServingRequest() {
        this.id = UUID.randomUUID();
        this.sources = new ArrayList<>();
        this.targets = new ArrayList<>();
    }

    public ServingRequest(UUID id, Ingredient dish, int count) {
        this.id = id;
        this.dish = dish;
        this.count = count;
        this.sources = new ArrayList<>();
        this.targets = new ArrayList<>();
    }

    // 上菜请求入队时所有成品已入库。未送达数量减去尚未取走的数量即为在途数量。
    public int carried() {
        int remaining = count;
        for (Source entry : sources) remaining -= entry.count();
        return Math.max(0, remaining);
    }

    public boolean canDeliver(UUID maid) {
        return carrier == null || carrier.equals(maid);
    }

    @Nullable
    public BlockPos returnPos() {
        return returnPos;
    }

    public void pickedUp(Source entry, int amount, UUID maid) {
        int index = sources.indexOf(entry);
        if (amount == entry.count()) sources.remove(index);
        else sources.set(index, new Source(entry.pos(), entry.count() - amount));
        returnPos = entry.pos();
        carrier = maid;
        resetRetry();
    }

    public void delivered(int amount) {
        count -= amount;
        if (carried() == 0) {
            returnPos = null;
            carrier = null;
        }
        resetRetry();
    }

    private void resetRetry() {
        retryAt = 0;
        failures = 0;
    }

    public int retryDelay(long now) {
        return (int) Math.max(0, Math.min(RETRY_INTERVAL, retryAt - now));
    }

    public boolean ready(long now) {
        return now >= retryAt;
    }

    public int retryOffset() {
        return failures;
    }

    public boolean retriesExhausted() {
        return failures >= MAX_RETRIES;
    }

    public void retryLater(long now) {
        failures++;
        retryAt = now + RETRY_INTERVAL;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID(TAG_ID, this.id);
        if (this.source != null) {
            tag.putUUID(TAG_SOURCE, this.source);
        }
        if (!this.dish.isEmpty()) {
            tag.putString(TAG_DISH, this.dish.toJson().toString());
        }
        tag.putInt(TAG_COUNT, this.count);
        if (failures > 0) {
            tag.putInt(TAG_FAILURES, failures);
            tag.putLong(TAG_RETRY_AT, retryAt);
        }
        if (returnPos != null) tag.putLong(TAG_RETURN_POS, returnPos.asLong());
        if (carrier != null) tag.putUUID(TAG_CARRIER, carrier);
        if (!this.sources.isEmpty()) {
            ListTag listTag = new ListTag();
            for (var source : sources) {
                listTag.add(CodecUtil.serialize(source, Source.CODEC));
            }
            tag.put(TAG_SOURCES, listTag);
        }
        if (!this.targets.isEmpty()) {
            ListTag listTag = new ListTag();
            for (var target : targets) {
                listTag.add(CodecUtil.serialize(target, Target.CODEC));
            }
            tag.put(TAG_TARGETS, listTag);
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        if (tag.hasUUID(TAG_ID)) {
            this.id = tag.getUUID(TAG_ID);
        }
        if (tag.hasUUID(TAG_SOURCE)) {
            this.source = tag.getUUID(TAG_SOURCE);
        }
        if (tag.contains(TAG_DISH)) {
            this.dish = readDish(tag.getString(TAG_DISH));
        } else {
            this.dish = Ingredient.EMPTY;
        }
        if (tag.contains(TAG_COUNT)) {
            this.count = tag.getInt(TAG_COUNT);
        }
        failures = tag.getInt(TAG_FAILURES);
        retryAt = tag.getLong(TAG_RETRY_AT);
        returnPos = tag.contains(TAG_RETURN_POS) ? BlockPos.of(tag.getLong(TAG_RETURN_POS)) : null;
        carrier = tag.hasUUID(TAG_CARRIER) ? tag.getUUID(TAG_CARRIER) : null;
        if (tag.contains(TAG_SOURCES)) {
            this.sources.clear();
            ListTag listTag = tag.getList(TAG_SOURCES, Tag.TAG_COMPOUND);
            for (int i = 0; i < listTag.size(); i++) {
                this.sources.add(CodecUtil.deserialize(listTag.getCompound(i), Source.CODEC));
            }
        }
        if (tag.contains(TAG_TARGETS)) {
            this.targets.clear();
            ListTag listTag = tag.getList(TAG_TARGETS, Tag.TAG_COMPOUND);
            for (int i = 0; i < listTag.size(); i++) {
                this.targets.add(CodecUtil.deserialize(listTag.getCompound(i), Target.CODEC));
            }
        }
    }

    public static ServingRequest fromNBT(CompoundTag tag) {
        ServingRequest request = new ServingRequest();
        request.deserializeNBT(tag);
        return request;
    }

    private static Ingredient readDish(String json) {
        try {
            JsonElement jsonElement = GsonHelper.parse(json);
            return Ingredient.fromJson(jsonElement);
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            MaidRestaurant.LOGGER.warn("Dropping the dish of a serving request; its ingredient cannot be read: {}",
                    throwable.toString());
            return Ingredient.EMPTY;
        }
    }

    public record Source(BlockPos pos, int count) {
        public static final Codec<Source> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    BlockPos.CODEC.fieldOf("pos").forGetter(Source::pos),
                    Codec.INT.fieldOf("count").forGetter(Source::count)
            ).apply(instance, Source::new)
        );
    }

    public enum Kind {
        STORAGE,
        PLACE_BLOCK;

        public static final Codec<Kind> CODEC = Codec.INT.xmap(
                value -> value == 1 ? PLACE_BLOCK : STORAGE,
                kind -> kind == PLACE_BLOCK ? 1 : 0);
    }

    public record Target(BlockPos pos, Kind type) {
        public static final Codec<Target> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    BlockPos.CODEC.fieldOf("pos").forGetter(Target::pos),
                    Kind.CODEC.fieldOf("type").forGetter(Target::type)
            ).apply(instance, Target::new)
        );

        public static Kind kindAt(Level level, BlockPos pos) {
            return MaidStorageRegistry.tryGetAt(level, pos) != null ? Kind.STORAGE : Kind.PLACE_BLOCK;
        }
    }
}
