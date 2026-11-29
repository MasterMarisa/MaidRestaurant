package com.mastermarisa.maid_restaurant.utils;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.util.INBTSerializable;

import javax.annotation.Nullable;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public class SerializerRegistry<T extends INBTSerializable<CompoundTag>> {
    private final Map<ResourceLocation, Function<CompoundTag, ? extends T>> deserializerByKey = new LinkedHashMap<>();
    public final Map<Class<? extends T>, ResourceLocation> keyByClass = new IdentityHashMap<>();

    public <U extends T> void register(
            ResourceLocation key,
            Class<U> type,
            Function<CompoundTag, U> deserializer) {
        deserializerByKey.put(key, deserializer);
        keyByClass.put(type, key);
    }

    public CompoundTag serialize(T value) {
        ResourceLocation key = keyByClass.get(value.getClass());
        if (key == null) {
            throw new IllegalArgumentException("Unregistered type: " + value.getClass().getName());
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("type", key.toString());
        tag.put("data", value.serializeNBT());
        return tag;
    }

    @Nullable
    public T tryDeserialize(@Nullable CompoundTag tag) {
        if (tag == null || !tag.contains("type", Tag.TAG_STRING)) {
            return null;
        }
        ResourceLocation type = ResourceLocation.tryParse(tag.getString("type"));
        if (type == null) {
            return null;
        }
        Function<CompoundTag, ? extends T> deserializer = deserializerByKey.get(type);
        return deserializer == null ? null : deserializer.apply(tag.getCompound("data"));
    }
}
