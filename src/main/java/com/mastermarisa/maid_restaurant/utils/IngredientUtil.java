package com.mastermarisa.maid_restaurant.utils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

/**
 * Ingredient helpers.
 * <p>
 * 1.20.1 serialised ingredients through {@code Ingredient#toNetwork}/{@code fromNetwork}; that pair is gone in 1.21.1
 * ({@code Ingredient} is codec based now). The mod only needs to keep an ingredient around for display and matching, so
 * ingredients are stored as the flattened list of their representative stacks. Tag based ingredients therefore resolve
 * to whatever items the tag contained when the tree was written — the same flattening the old network round trip did.
 */
public class IngredientUtil {
    private static final String TAG_ID = "id";
    private static final String TAG_COUNT = "count";

    public static ListTag toTag(Ingredient ingredient) {
        ListTag list = new ListTag();
        if (ingredient == null || ingredient.isEmpty()) {
            return list;
        }
        for (ItemStack stack : ingredient.getItems()) {
            if (stack.isEmpty()) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putString(TAG_ID, BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            entry.putInt(TAG_COUNT, Math.max(1, stack.getCount()));
            list.add(entry);
        }
        return list;
    }

    public static Ingredient fromTag(ListTag list) {
        if (list == null || list.isEmpty()) {
            return Ingredient.EMPTY;
        }
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(entry.getString(TAG_ID));
            if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
                continue;
            }
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id), Math.max(1, entry.getInt(TAG_COUNT)));
            stacks.add(stack);
        }
        return stacks.isEmpty() ? Ingredient.EMPTY : Ingredient.of(stacks.stream());
    }

    public static boolean equals(Ingredient a, Ingredient b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        if (a.isEmpty() || b.isEmpty()) {
            return a.isEmpty() && b.isEmpty();
        }

        ItemStack[] stacksA = a.getItems();
        ItemStack[] stacksB = b.getItems();
        if (stacksA.length != stacksB.length) {
            return false;
        }

        boolean[] matchedB = new boolean[stacksB.length];
        for (ItemStack stackA : stacksA) {
            boolean found = false;
            for (int i = 0; i < stacksB.length; i++) {
                if (!matchedB[i] && ItemStack.isSameItemSameComponents(stackA, stacksB[i])) {
                    matchedB[i] = true;
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    /**
     * @return {@code true} when the ingredient's tag representation holds at least one stack
     */
    public static boolean isPresent(Tag tag) {
        return tag instanceof ListTag list && !list.isEmpty();
    }
}
