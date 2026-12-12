package com.mastermarisa.maid_restaurant.menu;

import com.mastermarisa.maid_restaurant.block.RestaurantCoreBlock;
import com.mastermarisa.maid_restaurant.blockentity.RestaurantCoreBlockEntity;
import com.mastermarisa.maid_restaurant.core.ship.SpaceSupport;
import com.mastermarisa.maid_restaurant.init.ModContainers;
import com.mastermarisa.maid_restaurant.item.SpecialOrderItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;

public class RestaurantCoreContainer extends AbstractContainerMenu {
    public static final MenuType<RestaurantCoreContainer> TYPE = IMenuTypeExtension.create(RestaurantCoreContainer::new);

    private final BlockPos pos;
    @Nullable
    private final RestaurantCoreBlockEntity blockEntity;

    public RestaurantCoreContainer(int id, Inventory playerInv, BlockPos pos) {
        super(ModContainers.RESTAURANT_CORE_CONTAINER.get(), id);
        this.pos = pos;
        this.blockEntity = playerInv.player.level().getBlockEntity(pos) instanceof RestaurantCoreBlockEntity core
                ? core : null;

        ItemStackHandler inventory = this.blockEntity != null
                ? this.blockEntity.getInventory() : new ItemStackHandler(RestaurantCoreBlockEntity.SLOT_COUNT);
        for (int i = 0; i < RestaurantCoreBlockEntity.SLOT_COUNT; i++) {
            this.addSlot(new SlotItemHandler(inventory, i,
                    70 + (i % 4) * 21, 38 + (i / 4) * 21) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof SpecialOrderItem;
                }
            });
        }

        for (int si = 0; si < 3; ++si)
            for (int sj = 0; sj < 9; ++sj)
                this.addSlot(new Slot(playerInv, sj + (si + 1) * 9, 22 + sj * 20, 112 + si * 20));
        for (int si = 0; si < 9; ++si)
            this.addSlot(new Slot(playerInv, si, 22 + si * 20, 174));
    }

    public RestaurantCoreContainer(int id, Inventory playerInv, RegistryFriendlyByteBuf extraData) {
        this(id, playerInv, extraData.readBlockPos());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int i) {
        ItemStack stack1 = ItemStack.EMPTY;
        Slot slot = this.slots.get(i);
        if (slot.hasItem()) {
            ItemStack stack2 = slot.getItem();
            stack1 = stack2.copy();
            if (i < RestaurantCoreBlockEntity.SLOT_COUNT) {
                if (!this.moveItemStackTo(stack2, RestaurantCoreBlockEntity.SLOT_COUNT, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack2, 0, RestaurantCoreBlockEntity.SLOT_COUNT, false)) {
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
        return player.level().getBlockState(this.pos).getBlock() instanceof RestaurantCoreBlock
                && SpaceSupport.of(player).positionIn(this.pos)
                .distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) <= 64.0D;
    }

    public BlockPos getPos() {
        return this.pos;
    }

    @Nullable
    public RestaurantCoreBlockEntity getBlockEntity() {
        return this.blockEntity;
    }
}
