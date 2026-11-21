package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.blockentity.OrderBellBlockEntity;
import com.mastermarisa.maid_restaurant.client.gui.screen.BellMenuScreen;
import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.data.menu.OrderEntry;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.core.request.CookingRequest;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.uitls.ClientUtil;
import com.mastermarisa.maid_restaurant.uitls.ItemData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class BellMenuItem extends Item {
    private static final String TAG_ORDER_ENTRIES = "order_entries";

    public BellMenuItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.fail(stack);
        }

        boolean hasEntries = hasOrderEntries(stack);
        if (level.isClientSide() && !hasEntries) {
            BellMenuScreen.open(stack);
        }

        if (hasEntries) {
            if (player instanceof ServerPlayer serverPlayer) {
                clearOrderEntries(stack);
                MutableComponent component = Component.translatable("message.maid_restaurant.use_on_bell").withStyle(ChatFormatting.RED);
                serverPlayer.connection.send(new ClientboundSetActionBarTextPacket(component));
            }
            return InteractionResultHolder.fail(stack);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        ItemStack itemStack = context.getItemInHand();

        if (context.getHand() != InteractionHand.MAIN_HAND) {
            return InteractionResult.FAIL;
        }


        if (!hasOrderEntries(itemStack)) {
            return InteractionResult.PASS;
        }

        if (!(level.getBlockEntity(pos) instanceof OrderBellBlockEntity be)) {
            if (context.getPlayer() instanceof ServerPlayer player) {
                clearOrderEntries(itemStack);
                MutableComponent component = Component.translatable("message.maid_restaurant.use_on_bell").withStyle(ChatFormatting.RED);
                player.connection.send(new ClientboundSetActionBarTextPacket(component));
            }
            return InteractionResult.FAIL;
        }

        if (context.getPlayer() instanceof ServerPlayer player) {
            List<ServingRequest.Target> targets = be.getTargets();
            List<OrderEntry> entries = getOrderEntries(itemStack);
            for (OrderEntry order : entries) {
                RecipeNode root = order.getEntry().getRoot().copy();
                CookingRequest request = new CookingRequest(root);
                request.root.applyCount(LevelRecipeLookup.of(level), order.getCount());
                if (!targets.isEmpty()) {
                    request.bindRequest(root.getIngredient(), order.getCount());
                    request.boundRequest.targets = new ArrayList<>(targets);
                }
                CookingRequestBus.getInstance((ServerLevel) level).enqueue(getRestaurantKey(itemStack), request);
            }
            clearOrderEntries(itemStack);
            MutableComponent component = Component.translatable("message.maid_restaurant.order_success").withStyle(ChatFormatting.GREEN);
            player.connection.send(new ClientboundSetActionBarTextPacket(component));
        }
        return InteractionResult.SUCCESS;
    }

    public static RestaurantKey getRestaurantKey(ItemStack itemStack) {
        return RestaurantKey.get(itemStack);
    }

    public static void setRestaurantKey(ItemStack itemStack, RestaurantKey key, String ownerName) {
        RestaurantKey.set(itemStack, key, ownerName);
    }

    public static boolean hasOrderEntries(ItemStack itemStack) {
        return ItemData.peek(itemStack).contains(TAG_ORDER_ENTRIES);
    }

    public static List<OrderEntry> getOrderEntries(ItemStack itemStack) {
        CompoundTag tag = ItemData.peek(itemStack);
        List<OrderEntry> entries = new ArrayList<>();
        if (tag.contains(TAG_ORDER_ENTRIES)) {
            ListTag listTag = tag.getList(TAG_ORDER_ENTRIES, Tag.TAG_COMPOUND);
            for (int i = 0; i < listTag.size(); i++) {
                entries.add(OrderEntry.fromNBT(listTag.getCompound(i)));
            }
        }
        return entries;
    }

    public static void setOrderEntries(ItemStack itemStack, List<OrderEntry> entries) {
        ListTag listTag = new ListTag();
        for (OrderEntry entry : entries) {
            listTag.add(entry.serializeNBT());
        }
        CompoundTag tag = ItemData.get(itemStack);
        tag.put(TAG_ORDER_ENTRIES, listTag);
        ItemData.save(itemStack, tag);
    }

    public static void clearOrderEntries(ItemStack itemStack) {
        if (!hasOrderEntries(itemStack)) {
            return;
        }
        CompoundTag tag = ItemData.get(itemStack);
        tag.remove(TAG_ORDER_ENTRIES);
        ItemData.save(itemStack, tag);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean isFoil(ItemStack itemStack) {
        return hasOrderEntries(itemStack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide() || isSelected) {
            return;
        }

        clearOrderEntries(stack);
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
