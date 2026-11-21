package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.inventory.container.ChefLicenseContainer;
import com.mastermarisa.maid_restaurant.uitls.ItemData;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import javax.annotation.Nullable;

public class ChefLicenseItem extends Item implements MenuProvider {
    private static final String TAG_INVENTORY = "inventory";

    public ChefLicenseItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            // 1.21.1: NetworkHooks#openScreen is gone; vanilla ServerPlayer#openMenu carries the extra data
            // through a RegistryFriendlyByteBuf, hence the ItemStack stream codec instead of the old writeItem.
            serverPlayer.openMenu(this, buf -> ItemStack.STREAM_CODEC.encode(buf, stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public static RestaurantKey getRestaurantKey(ItemStack itemStack) {
        return RestaurantKey.get(itemStack);
    }

    public static void setRestaurantKey(ItemStack itemStack, RestaurantKey key, String ownerName) {
        RestaurantKey.set(itemStack, key, ownerName);
    }

    /**
     * 1.21.1 NeoForge needs a registry lookup to (de)serialise item stacks. The license slots only accept
     * {@link ZoneDefinitionItem}s whose payload is plain NBT, so the built-in fallback is sufficient; the running
     * server's registries are preferred whenever they are around.
     */
    private static HolderLookup.Provider dataProvider() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null ? server.registryAccess() : RegistryAccess.EMPTY;
    }

    public static ItemStackHandler getInventory(ItemStack stack) {
        ItemStackHandler handler = new ItemStackHandler(12);
        CompoundTag tag = ItemData.peek(stack);
        if (tag.contains(TAG_INVENTORY)) {
            handler.deserializeNBT(dataProvider(), tag.getCompound(TAG_INVENTORY));
        }
        return handler;
    }

    public static void setInventory(ItemStack stack, ItemStackHandler handler) {
        CompoundTag tag = ItemData.get(stack);
        tag.put(TAG_INVENTORY, handler.serializeNBT(dataProvider()));
        ItemData.save(stack, tag);
    }

    @Override
    public Component getDisplayName() {
        return Component.empty();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ChefLicenseContainer(id, inv, player.getMainHandItem());
    }
}
