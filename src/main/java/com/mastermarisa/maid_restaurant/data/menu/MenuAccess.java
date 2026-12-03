package com.mastermarisa.maid_restaurant.data.menu;

import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.item.MenuKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public final class MenuAccess {
    private MenuAccess() {
    }

    public static boolean isMenu(ItemStack stack) {
        return MenuKind.of(stack) != null;
    }

    public static boolean canEdit(ServerPlayer player, ItemStack stack) {
        if (!isMenu(stack)) {
            return false;
        }
        RestaurantKey key = RestaurantKey.get(stack);
        if (key.isEmpty()) {
            return true;
        }
        RestaurantRegistry registry = RestaurantRegistry.of(player);
        UUID owner = registry.ownerOf(key.uuid());
        if (owner != null) {
            return owner.equals(player.getUUID());
        }
        UUID cachedOwner = RestaurantKey.getOwner(stack);
        return cachedOwner == null || cachedOwner.equals(player.getUUID());
    }

    public static void notifyDenied(ServerPlayer player) {
        player.displayClientMessage(RestaurantRegistry.failMessage(RestaurantRegistry.Fail.NOT_OWNER), true);
    }
}
