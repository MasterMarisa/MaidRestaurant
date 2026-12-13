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

    public Source getFirstSource() {
        return this.sources.get(0);
    }

    public void removeFirstSource() {
        this.sources.remove(0);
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
