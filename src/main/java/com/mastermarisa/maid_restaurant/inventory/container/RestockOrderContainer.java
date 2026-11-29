package com.mastermarisa.maid_restaurant.inventory.container;

import com.mastermarisa.maid_restaurant.init.ModContainers;
import com.mastermarisa.maid_restaurant.item.CookingGuideItem;
import com.mastermarisa.maid_restaurant.item.RestockOrderItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public class RestockOrderContainer extends AbstractContainerMenu {
    public static final MenuType<RestockOrderContainer> TYPE = IForgeMenuType.create(RestockOrderContainer::new);

    private final ItemStack order;
    private final ItemStackHandler inventory;

    public RestockOrderContainer(int id, Inventory playerInv, ItemStack order) {
        super(ModContainers.RESTOCK_ORDER_CONTAINER.get(), id);
        this.order = order;
        this.inventory = RestockOrderItem.getInventory(order);

        this.addSlot(new OrderSlotHandler(inventory, RestockOrderItem.SLOT_RECIPE, 68, 34, order));

        for (int si = 0; si < 3; ++si)
            for (int sj = 0; sj < 9; ++sj)
                this.addSlot(new Slot(playerInv, sj + (si + 1) * 9, 8 + sj * 18, 84 + si * 18));
        for (int si = 0; si < 9; ++si)
            this.addSlot(new Slot(playerInv, si, 8 + si * 18, 142));
    }

    public RestockOrderContainer(int id, Inventory playerInv, FriendlyByteBuf extraData) {
        this(id, playerInv, extraData.readItem());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int i) {
        ItemStack stack1 = ItemStack.EMPTY;
        Slot slot = this.slots.get(i);
        if (slot.hasItem()) {
            ItemStack stack2 = slot.getItem();
            stack1 = stack2.copy();
            if (i == 0) {
                if (!this.moveItemStackTo(stack2, 1, 37, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack2, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
            if (stack2.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return stack1;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getMainHandItem().getItem() instanceof RestockOrderItem;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide()) {
            RestockOrderItem.setInventory(this.order, this.inventory);
        }
    }

    public ItemStack getOrder() {
        return this.order;
    }

    private static class OrderSlotHandler extends SlotItemHandler {
        private final ItemStack order;

        public OrderSlotHandler(IItemHandler itemHandler, int index, int xPosition, int yPosition, ItemStack order) {
            super(itemHandler, index, xPosition, yPosition);
            this.order = order;
        }

        @Override
        public void setChanged() {
            RestockOrderItem.setInventory(this.order, (ItemStackHandler) this.getItemHandler());
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getItem() instanceof CookingGuideItem;
        }
    }
}
