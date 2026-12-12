package com.mastermarisa.maid_restaurant.core.tree;

import com.mastermarisa.maid_restaurant.api.ICookCapability;
import com.mastermarisa.maid_restaurant.core.cook.CookCapabilityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;

public record RecipeStep(ResourceLocation capabilityID, ResourceLocation recipeId) {
    private static final String TAG_CAPABILITY_ID = "capability_id";
    private static final String TAG_RECIPE_ID = "recipe_id";

    @Nullable
    public ICookCapability getCapability() {
        return CookCapabilityRegistry.get(capabilityID);
    }

    public RecipeStep copy() {
        return new RecipeStep(capabilityID, recipeId);
    }

    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_CAPABILITY_ID, capabilityID.toString());
        tag.putString(TAG_RECIPE_ID, recipeId.toString());
        return tag;
    }

    @Nullable
    public static RecipeStep fromNBT(CompoundTag tag) {
        if (!tag.contains(TAG_CAPABILITY_ID) || !tag.contains(TAG_RECIPE_ID)) {
            return null;
        }
        ResourceLocation capabilityID = ResourceLocation.tryParse(tag.getString(TAG_CAPABILITY_ID));
        ResourceLocation recipeId = ResourceLocation.tryParse(tag.getString(TAG_RECIPE_ID));
        if (capabilityID == null || recipeId == null) {
            return null;
        }
        return new RecipeStep(capabilityID, recipeId);
    }
}
