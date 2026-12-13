package com.mastermarisa.maid_restaurant.core.serve;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.api.IMaidStorage;
import com.mastermarisa.maid_restaurant.api.IServeBehavior;
import com.mastermarisa.maid_restaurant.core.storage.MaidStorageRegistry;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

public class StorageServeBehavior implements IServeBehavior {
    public static final ResourceLocation ID = MaidRestaurant.modLoc("storage");

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public boolean isValidTarget(ServerLevel level, BlockPos pos, ItemStack dish) {
        return MaidStorageRegistry.tryGetAt(level, pos) != null;
    }

    @Override
    public int serve(ServerLevel level, EntityMaid maid, BlockPos pos, Ingredient dish, int amount) {
        if (amount <= 0) return 0;

        IMaidStorage storage = MaidStorageRegistry.tryGetAt(level, pos);
        if (storage == null) return 0;

        IItemHandler maidInv = maid.getAvailableInv(false);
        List<ItemStack> taken = InvUtil.extractPartial(maidInv, amount, dish, false);
        if (taken.isEmpty()) return 0;

        int served = 0;
        for (ItemStack stack : taken) {
            ItemStack rest = storage.insert(level, pos, stack.copy(), false);
            int accepted = stack.getCount() - rest.getCount();
            if (accepted <= 0) continue;
            stack.shrink(accepted);
            served += accepted;
        }

        for (ItemStack stack : taken) {
            if (!stack.isEmpty()) {
                InvUtil.getItemToMaid(maid, stack);
            }
        }
        if (served > 0) {
            maid.swing(InteractionHand.MAIN_HAND);
        }
        return served;
    }
}
