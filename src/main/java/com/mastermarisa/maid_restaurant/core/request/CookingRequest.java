package com.mastermarisa.maid_restaurant.core.request;

import com.mastermarisa.maid_restaurant.core.tree.ExecutionNode;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class CookingRequest implements INBTSerializable<CompoundTag> {
    private static final String TAG_ID = "id";
    private static final String TAG_ROOT = "root";
    private static final String TAG_BOUND_REQUEST = "bound_request";

    public UUID id;
    public ExecutionNode root;
    @Nullable
    public ServingRequest boundRequest;

    private CookingRequest() {
        this.id = UUID.randomUUID();
    }

    public CookingRequest(RecipeNode recipeRoot) {
        this.id = UUID.randomUUID();
        this.root = ExecutionNode.fromRecipeTree(recipeRoot);
    }

    public ServingRequest bindRequest(Ingredient dish, int count) {
        this.boundRequest = new ServingRequest(this.id, dish, count);
        return this.boundRequest;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID(TAG_ID, this.id);
        tag.put(TAG_ROOT, this.root.getRecipeNode().serializeNBT());
        if (this.boundRequest != null) {
            tag.put(TAG_BOUND_REQUEST, this.boundRequest.serializeNBT());
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        if (tag.hasUUID(TAG_ID)) {
            this.id = tag.getUUID(TAG_ID);
        }
        if (tag.contains(TAG_ROOT)) {
            RecipeNode recipeRoot = RecipeNode.fromNBT(tag.getCompound(TAG_ROOT));
            this.root = ExecutionNode.fromRecipeTree(recipeRoot);
        }
        if (tag.contains(TAG_BOUND_REQUEST)) {
            this.boundRequest = ServingRequest.fromNBT(tag.getCompound(TAG_BOUND_REQUEST));
            this.boundRequest.id = this.id;
        }
    }

    public static CookingRequest fromNBT(CompoundTag tag) {
        CookingRequest request = new CookingRequest();
        request.deserializeNBT(tag);
        return request;
    }
}
