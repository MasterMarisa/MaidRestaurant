package com.mastermarisa.maid_restaurant.data.menu;

import com.mastermarisa.maid_restaurant.utils.ItemData;
import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class MenuData {
    public static final String TAG_INDEX_LIST = "index_list";
    public static final String TAG_ENTRY_LIST = "entry_list";

    private MenuData() {
    }

    public static Map<Integer, MenuEntry> getEntries(ItemStack itemStack) {
        CompoundTag tag = ItemData.peek(itemStack);
        Int2ObjectLinkedOpenHashMap<MenuEntry> map = new Int2ObjectLinkedOpenHashMap<>();
        if (tag.contains(TAG_ENTRY_LIST) && tag.contains(TAG_INDEX_LIST)) {
            int[] indexList = tag.getIntArray(TAG_INDEX_LIST);
            ListTag entryList = tag.getList(TAG_ENTRY_LIST, Tag.TAG_COMPOUND);
            if (indexList.length == entryList.size()) {
                for (int i = 0; i < indexList.length; i++) {
                    MenuEntry entry = new MenuEntry();
                    entry.deserializeNBT(entryList.getCompound(i));
                    map.put(indexList[i], entry);
                }
            }
        }
        return map;
    }

    public static void setEntries(ItemStack itemStack, Map<Integer, MenuEntry> map) {
        List<Integer> indexList = new ArrayList<>();
        ListTag entryList = new ListTag();
        for (var entry : map.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            indexList.add(entry.getKey());
            entryList.add(entry.getValue().serializeNBT());
        }

        CompoundTag tag = ItemData.get(itemStack);
        tag.putIntArray(TAG_INDEX_LIST, indexList);
        tag.put(TAG_ENTRY_LIST, entryList);
        ItemData.save(itemStack, tag);
    }
}
