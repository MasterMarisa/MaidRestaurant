package com.mastermarisa.maid_restaurant.blockentity;

import com.mastermarisa.maid_restaurant.api.ISpecialOrder;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.init.ModBlocks;
import com.mastermarisa.maid_restaurant.item.SpecialOrderItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class RestaurantCoreBlockEntity extends BaseBlockEntity {
    private static final String TAG_INVENTORY = "inventory";
    private static final String TAG_RESTAURANT = "restaurant";
    private static final String TAG_OWNER = "owner";
    public static final int SLOT_COUNT = 12;
    private static final int PROCESS_INTERVAL = 20;
    private static final int CYCLE = PROCESS_INTERVAL * SLOT_COUNT;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            RestaurantCoreBlockEntity.this.setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof SpecialOrderItem;
        }
    };

    @Nullable
    private RestaurantKey restaurant;
    @Nullable
    private UUID owner;
    private final int phase;

    public RestaurantCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.RESTAURANT_CORE_BE.get(), pos, state);
        this.phase = Math.floorMod(pos.hashCode(), CYCLE);
    }

    public void serverTick() {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.restaurant == null || this.restaurant.isEmpty()) {
            return;
        }
        long time = serverLevel.getGameTime() + this.phase;
        if (time % PROCESS_INTERVAL != 0) {
            return;
        }

        int index = (int) (time / PROCESS_INTERVAL % SLOT_COUNT);
        ItemStack order = this.inventory.getStackInSlot(index);
        if (!(order.getItem() instanceof SpecialOrderItem specialOrder)) {
            return;
        }
        ISpecialOrder processor = specialOrder.getProcessor();
        if (processor == null) {
            return;
        }
        if (processor.process(serverLevel, this.restaurant, order)) {
            this.setChanged();
        }
    }

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    @Nullable
    public RestaurantKey getRestaurant() {
        return this.restaurant;
    }

    @Nullable
    public UUID getOwner() {
        return this.owner;
    }

    public void setRestaurant(@Nullable RestaurantKey restaurant, @Nullable UUID owner) {
        this.restaurant = restaurant;
        this.owner = owner;
        this.refresh();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (this.restaurant != null) {
            tag.put(TAG_RESTAURANT, this.restaurant.toTag());
            if (this.owner != null) {
                tag.putUUID(TAG_OWNER, this.owner);
            }
        }
        return tag;
    }

    public void dropContents(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return;
        }
        for (int i = 0; i < this.inventory.getSlots(); i++) {
            ItemStack stack = this.inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Block.popResource(level, pos, stack);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(TAG_INVENTORY, this.inventory.serializeNBT(registries));
        if (this.restaurant != null) {
            tag.put(TAG_RESTAURANT, this.restaurant.toTag());
            if (this.owner != null) {
                tag.putUUID(TAG_OWNER, this.owner);
            }
        }
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_INVENTORY)) {
            this.inventory.deserializeNBT(registries, tag.getCompound(TAG_INVENTORY));
        }
        if (tag.contains(TAG_RESTAURANT)) {
            RestaurantKey restaurant = RestaurantKey.fromTag(tag.getCompound(TAG_RESTAURANT));
            this.restaurant = restaurant.isEmpty() ? null : restaurant;
            this.owner = tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
        }
    }
}
