package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.api.ISpecialOrder;
import com.mastermarisa.maid_restaurant.core.order.RestockOrderProcessor;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSelection;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSlot;
import com.mastermarisa.maid_restaurant.data.zone.ZoneStorage;
import com.mastermarisa.maid_restaurant.menu.RestockOrderContainer;
import com.mastermarisa.maid_restaurant.utils.ItemData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class RestockOrderItem extends SpecialOrderItem implements MenuProvider, IZoneHolder {
    private static final String TAG_ORDER_ID = "order_id";
    private static final String TAG_INVENTORY = "inventory";
    private static final String TAG_COUNT = "count";
    private static final String TAG_MAX_BATCH = "max_batch";
    private static final Set<ZoneSlot> ZONE_SLOTS = Set.of(ZoneSlot.AREA);
    public static final int SLOT_RECIPE = 0;
    public static final int MAX_COUNT = 4096;

    public RestockOrderItem(Properties properties) {
        super(properties);
    }

    @Override
    public ISpecialOrder getProcessor() {
        return RestockOrderProcessor.INSTANCE;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return ZoneSelection.isSelecting(stack) || super.isFoil(stack);
    }

    @Override
    public Set<ZoneSlot> zoneSlots() {
        return ZONE_SLOTS;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return ZoneSelectionHandler.onUseBlock(stack, context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.fail(stack);
        }
        if (ZoneSelection.isSelecting(stack)) {
            if (!level.isClientSide()) {
                ZoneSelectionHandler.onUseAir(stack, player);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            // 1.21.1: NetworkHooks#openScreen is gone; vanilla ServerPlayer#openMenu carries the extra data
            // through a RegistryFriendlyByteBuf, hence the ItemStack stream codec instead of the old writeItem.
            serverPlayer.openMenu(this, buf -> ItemStack.STREAM_CODEC.encode(buf, stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public static UUID getOrderId(ItemStack itemStack) {
        CompoundTag tag = ItemData.peek(itemStack);
        if (tag.hasUUID(TAG_ORDER_ID)) {
            return tag.getUUID(TAG_ORDER_ID);
        }
        UUID id = UUID.randomUUID();
        CompoundTag edited = ItemData.get(itemStack);
        edited.putUUID(TAG_ORDER_ID, id);
        ItemData.save(itemStack, edited);
        return id;
    }

    public static boolean hasOrderId(ItemStack itemStack) {
        return ItemData.peek(itemStack).hasUUID(TAG_ORDER_ID);
    }

    public static int getCount(ItemStack itemStack) {
        return ItemData.peek(itemStack).getInt(TAG_COUNT);
    }

    public static void setCount(ItemStack itemStack, int count) {
        CompoundTag tag = ItemData.get(itemStack);
        tag.putInt(TAG_COUNT, Mth.clamp(count, 0, MAX_COUNT));
        ItemData.save(itemStack, tag);
    }

    public static int getMaxBatch(ItemStack itemStack) {
        CompoundTag tag = ItemData.peek(itemStack);
        if (!tag.contains(TAG_MAX_BATCH)) {
            return 0;
        }
        return Mth.clamp(tag.getInt(TAG_MAX_BATCH), 0, RestockOrderProcessor.MAX_BATCH);
    }

    public static void setMaxBatch(ItemStack itemStack, int maxBatch) {
        CompoundTag tag = ItemData.get(itemStack);
        tag.putInt(TAG_MAX_BATCH, Mth.clamp(maxBatch, 0, RestockOrderProcessor.MAX_BATCH));
        ItemData.save(itemStack, tag);
    }

    public static Component describeMaxBatch(int maxBatch) {
        return maxBatch > 0
                ? Component.literal(String.valueOf(maxBatch))
                : Component.translatable("gui.maid_restaurant.unlimited");
    }

    @Nullable
    public static AbstractZone getZone(ItemStack itemStack) {
        return ZoneStorage.get(itemStack, ZoneSlot.AREA);
    }

    @Nullable
    public static RecipeNode getRecipe(ItemStack itemStack) {
        return getRecipe(getInventory(itemStack));
    }

    @Nullable
    public static ItemStack getTarget(ItemStack itemStack) {
        return getTarget(getInventory(itemStack));
    }

    @Nullable
    public static ItemStack getTarget(ItemStackHandler inventory) {
        ItemStack guide = inventory.getStackInSlot(SLOT_RECIPE);
        if (!(guide.getItem() instanceof CookingGuideItem)) {
            return null;
        }
        Ingredient ingredient = CookingGuideItem.getRecipeIngredient(guide);
        if (ingredient == null) {
            return null;
        }
        ItemStack[] items = ingredient.getItems();
        return items.length > 0 ? items[0] : null;
    }

    @Nullable
    public static RecipeNode getRecipe(ItemStackHandler inventory) {
        ItemStack guide = inventory.getStackInSlot(SLOT_RECIPE);
        if (!(guide.getItem() instanceof CookingGuideItem)) {
            return null;
        }
        CompoundTag tag = CookingGuideItem.getRecipeRoot(guide);
        if (tag.isEmpty()) {
            return null;
        }
        return RecipeNode.fromNBT(tag);
    }

    /**
     * 1.21.1 NeoForge needs a registry lookup to (de)serialise item stacks. The order slots only accept
     * {@link ZoneStorage} entries and {@link CookingGuideItem}s whose payload is plain NBT, so the built-in
     * fallback is sufficient; the running server's registries are preferred whenever they are around.
     */
    private static HolderLookup.Provider dataProvider() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null ? server.registryAccess() : RegistryAccess.EMPTY;
    }

    public static ItemStackHandler getInventory(ItemStack stack) {
        ItemStackHandler handler = new ItemStackHandler(1);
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
        return new RestockOrderContainer(id, inv, player.getMainHandItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag isAdvanced) {
        super.appendHoverText(stack, context, tooltip, isAdvanced);
        ItemStackHandler inventory = getInventory(stack);
        ItemStack target = getTarget(inventory);
        if (target == null) {
            tooltip.add(Component.translatable("tooltip.maid_restaurant.no_recipe").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            Component value = Component.translatable("tooltip.maid_restaurant.target", target.getHoverName())
                    .withStyle(ChatFormatting.GRAY);
            tooltip.add(value);
            tooltip.add(Component.translatable("tooltip.maid_restaurant.count", getCount(stack)).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.maid_restaurant.max_batch",
                    describeMaxBatch(getMaxBatch(stack))).withStyle(ChatFormatting.GRAY));
        }
        AbstractZone zone = getZone(stack);
        if (zone == null) {
            tooltip.add(Component.translatable("tooltip.maid_restaurant.no_zone").withStyle(ChatFormatting.DARK_GRAY));
        } else if (zone.size() > RestockOrderProcessor.MAX_VOLUME) {
            Component warning = Component.translatable("tooltip.maid_restaurant.zone_too_large",
                    zone.size(), RestockOrderProcessor.MAX_VOLUME).withStyle(ChatFormatting.RED);
            tooltip.add(warning);
        }
    }
}
