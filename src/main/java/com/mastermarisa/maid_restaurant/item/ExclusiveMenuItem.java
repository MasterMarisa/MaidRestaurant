package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.client.gui.screen.ExclusiveMenuScreen;
import com.mastermarisa.maid_restaurant.core.storage.StorageRegistry;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.uitls.ClientUtil;
import com.mastermarisa.maid_restaurant.uitls.CodecUtil;
import com.mastermarisa.maid_restaurant.uitls.ItemData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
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

import java.util.ArrayList;
import java.util.List;

public class ExclusiveMenuItem extends Item {
    private static final String TAG_TARGETS = "targets";
    private static final String TAG_SELECTING_TARGETS = "selecting_targets";

    public ExclusiveMenuItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        if (context.getHand() != InteractionHand.MAIN_HAND) {
            return InteractionResult.FAIL;
        }

        if (!isSelectingTargets(context.getItemInHand())) {
            return super.onItemUseFirst(stack, context);
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        Player player = context.getPlayer();
        if (player == null || player.isSecondaryUseActive()) {
            if (!level.isClientSide()) {
                setSelectingTargets(stack, false);
                if (player instanceof ServerPlayer serverPlayer) {
                    Component message = Component.translatable("message.maid_restaurant.position_saved").withStyle(ChatFormatting.GREEN);
                    serverPlayer.connection.send(new ClientboundSetActionBarTextPacket(message));
                }
            }
            return InteractionResult.SUCCESS;
        }

        BlockPos pos = context.getClickedPos();
        Direction direction = context.getClickedFace();
        if (direction == Direction.UP || direction == Direction.DOWN) {
            pos = pos.relative(direction);
        }

        List<ServingRequest.Target> targets = getTargets(stack);
        boolean removed = false;
        for (int i = 0; i < targets.size(); i++) {
            ServingRequest.Target target = targets.get(i);
            if (target.pos().equals(pos)) {
                targets.remove(i);
                removed = true;
                break;
            }
        }
        if (!removed) {
            int type = StorageRegistry.tryGetAt(level, pos) != null ? 0 : 1;
            targets.add(new ServingRequest.Target(pos, type));
        }
        setTargets(stack, targets);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.fail(stack);
        }

        if (level.isClientSide() && !isSelectingTargets(stack)) {
            ExclusiveMenuScreen.open(stack);
        }

        if (isSelectingTargets(stack)) {
            boolean save = player.isSecondaryUseActive();
            if (player instanceof ServerPlayer serverPlayer) {
                setSelectingTargets(stack, false);
                if (!save) {
                    setTargets(stack, List.of());
                }
                Component message = save ? Component.translatable("message.maid_restaurant.position_saved").withStyle(ChatFormatting.GREEN)
                        : Component.translatable("message.maid_restaurant.sneak_to_save").withStyle(ChatFormatting.RED);
                serverPlayer.connection.send(new ClientboundSetActionBarTextPacket(message));
            }
            return save ? InteractionResultHolder.success(stack) : InteractionResultHolder.fail(stack);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public static RestaurantKey getRestaurantKey(ItemStack itemStack) {
        return RestaurantKey.get(itemStack);
    }

    public static void setRestaurantKey(ItemStack itemStack, RestaurantKey key, String ownerName) {
        RestaurantKey.set(itemStack, key, ownerName);
    }

    public static List<ServingRequest.Target> getTargets(ItemStack itemStack) {
        CompoundTag tag = ItemData.peek(itemStack);
        List<ServingRequest.Target> targets = new ArrayList<>();
        if (tag.contains(TAG_TARGETS)) {
            ListTag listTag = tag.getList(TAG_TARGETS, Tag.TAG_COMPOUND);
            for (int i = 0; i < listTag.size(); i++) {
                targets.add(CodecUtil.deserialize(listTag.getCompound(i), ServingRequest.Target.CODEC));
            }
        }
        return targets;
    }

    public static void setTargets(ItemStack itemStack, List<ServingRequest.Target> targets) {
        ListTag listTag = new ListTag();
        for (ServingRequest.Target target : targets) {
            listTag.add(CodecUtil.serialize(target, ServingRequest.Target.CODEC));
        }
        CompoundTag tag = ItemData.get(itemStack);
        tag.put(TAG_TARGETS, listTag);
        ItemData.save(itemStack, tag);
    }

    public static boolean isSelectingTargets(ItemStack itemStack) {
        CompoundTag tag = ItemData.peek(itemStack);
        if (tag.contains(TAG_SELECTING_TARGETS)) {
            return tag.getBoolean(TAG_SELECTING_TARGETS);
        }
        return false;
    }

    public static void setSelectingTargets(ItemStack itemStack, boolean value) {
        CompoundTag tag = ItemData.get(itemStack);
        tag.putBoolean(TAG_SELECTING_TARGETS, value);
        ItemData.save(itemStack, tag);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean isFoil(ItemStack itemStack) {
        return isSelectingTargets(itemStack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide() || isSelected) {
            return;
        }

        if (isSelectingTargets(stack)) {
            setTargets(stack, List.of());
            setSelectingTargets(stack, false);
        }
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
