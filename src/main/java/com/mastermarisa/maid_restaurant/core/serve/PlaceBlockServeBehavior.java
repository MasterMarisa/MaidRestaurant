package com.mastermarisa.maid_restaurant.core.serve;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.api.IServeBehavior;
import com.mastermarisa.maid_restaurant.core.ship.SpaceSupport;
import com.mastermarisa.maid_restaurant.utils.InvUtil;
import com.mastermarisa.maid_restaurant.utils.PosUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class PlaceBlockServeBehavior implements IServeBehavior {
    public static final ResourceLocation ID = MaidRestaurant.modLoc("place_block");

    @Override
    public ResourceLocation getID() { return ID; }

    @Override
    public int getPriority() { return 10; }

    @Override
    public boolean isValidTarget(ServerLevel level, BlockPos pos, ItemStack dish) {
        return dish.getItem() instanceof BlockItem && canPlaceAt(level, pos);
    }

    @Override
    public int serve(ServerLevel level, EntityMaid maid, BlockPos pos, Ingredient dish, int amount) {
        if (amount <= 0 || !canPlaceAt(level, pos)) return 0;

        List<ItemStack> taken = InvUtil.extractFull(maid.getAvailableInv(false), 1, dish, false);
        if (taken.isEmpty()) return 0;

        ItemStack stack = taken.get(0);
        Vec3 self = SpaceSupport.of(maid).positionIn(pos);
        Direction dir = PosUtil.getHorizontalDirection(
                pos.getX() - self.x, pos.getZ() - self.z);
        boolean placed = maid.placeItemBlock(InteractionHand.MAIN_HAND, pos, dir, stack.copyWithCount(1));
        if (placed) {
            stack.shrink(1);
            maid.swing(InteractionHand.MAIN_HAND);
        }
        if (!stack.isEmpty()) {
            InvUtil.getItemToMaid(maid, stack);
        }
        return placed ? 1 : 0;
    }

    private static boolean canPlaceAt(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).canBeReplaced()
                && level.getEntities(null, new AABB(pos)).isEmpty();
    }
}
