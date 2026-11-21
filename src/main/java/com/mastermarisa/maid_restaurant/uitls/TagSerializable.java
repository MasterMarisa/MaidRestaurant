package com.mastermarisa.maid_restaurant.uitls;

import net.minecraft.nbt.CompoundTag;

/**
 * Simple tag (de)serialization contract used by the mod's own data holders.
 * <p>
 * NeoForge 1.21.1 requires a {@code HolderLookup.Provider} for {@code INBTSerializable}; none of
 * these holders store registry backed data, so they keep the compact signature and use this
 * interface instead.
 */
public interface TagSerializable {
    CompoundTag serializeNBT();

    void deserializeNBT(CompoundTag tag);
}
