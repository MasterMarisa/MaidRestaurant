package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.client.gui.screen.RestaurantManualBindingScreen;
import com.mastermarisa.maid_restaurant.client.gui.screen.RestaurantManualScreen;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.uitls.ClientUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class RestaurantManualItem extends Item {
    public RestaurantManualItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide()) {
            RestaurantKey restaurant = getRestaurantKey(stack);
            if (restaurant.isEmpty() || player.isSecondaryUseActive()) {
                RestaurantManualBindingScreen.open(stack);
            } else {
                RestaurantManualScreen.open(stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public static RestaurantKey getRestaurantKey(ItemStack itemStack) {
        return RestaurantKey.get(itemStack);
    }

    public static void setRestaurantKey(ItemStack itemStack, RestaurantKey key, String ownerName) {
        RestaurantKey.set(itemStack, key, ownerName);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag isAdvanced) {
        super.appendHoverText(stack, context, tooltip, isAdvanced);
        RestaurantKey restaurant = getRestaurantKey(stack);
        if (!restaurant.isEmpty()) {
            String text = restaurant.name();
            String ownerName = RestaurantKey.getOwnerName(stack);
            Level level = context.level();
            if (!ownerName.isEmpty() && level != null && level.isClientSide()
                    && !ClientUtil.isLocalPlayer(restaurant.owner())) {
                text = "%s（%s）".formatted(text, ownerName);
            }
            Component component = Component.literal(text).withStyle(ChatFormatting.GRAY);
            tooltip.add(component);
        }
    }
}
