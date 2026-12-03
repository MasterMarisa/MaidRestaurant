package com.mastermarisa.maid_restaurant.item;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.client.gui.screen.CookingGuideScreen;
import com.mastermarisa.maid_restaurant.utils.IngredientUtil;
import com.mastermarisa.maid_restaurant.utils.ItemData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CookingGuideItem extends Item {
    public static final ResourceLocation HAS_RECIPE_PROPERTY = MaidRestaurant.modLoc("has_recipe");
    private static final String TAG_RECIPE_ROOT = "recipe_root";
    /** Written by {@code core.tree.RecipeNode#serializeNBT} as {@code IngredientUtil#toTag}. */
    private static final String TAG_INGREDIENT = "ingredient";
    private static final String TAG_COUNT = "count";

    public CookingGuideItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide()) {
            CookingGuideScreen.open(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public static CompoundTag getRecipeRoot(ItemStack itemStack) {
        CompoundTag tag = ItemData.peek(itemStack);
        if (tag.contains(TAG_RECIPE_ROOT)) {
            return tag.getCompound(TAG_RECIPE_ROOT);
        }
        return new CompoundTag();
    }

    public static void setRecipeRoot(ItemStack itemStack, CompoundTag root) {
        CompoundTag tag = ItemData.get(itemStack);
        tag.put(TAG_RECIPE_ROOT, root);
        ItemData.save(itemStack, tag);
    }

    @Nullable
    public static Ingredient getRecipeIngredient(ItemStack itemStack) {
        return readIngredient(getRecipeRoot(itemStack));
    }

    public static boolean hasRecipe(ItemStack stack) {
        CompoundTag tag = getRecipeRoot(stack);
        if (tag.isEmpty()) {
            return false;
        }

        if (!tag.contains(TAG_COUNT) || !tag.contains(TAG_INGREDIENT)) {
            return false;
        }

        int count = tag.getInt(TAG_COUNT);
        if (count <= 0) {
            return false;
        }

        Ingredient ingredient = readIngredient(tag);
        return ingredient != null && !ingredient.isEmpty();
    }

    /**
     * Reads the ingredient stored in a recipe root tag.
     * <p>
     * 1.20.1 stored it as the raw {@code Ingredient#toNetwork} byte array. That format cannot be decoded in
     * 1.21.1 (both {@code toNetwork} and {@code fromNetwork} are gone), so old worlds keep their tree layout but
     * lose the ingredient until the guide is re-saved; {@link IngredientUtil} now owns the single NBT layout.
     */
    @Nullable
    private static Ingredient readIngredient(CompoundTag root) {
        Tag stored = root.get(TAG_INGREDIENT);
        if (!IngredientUtil.isPresent(stored)) {
            return null;
        }
        Ingredient ingredient = IngredientUtil.fromTag((ListTag) stored);
        return ingredient.isEmpty() ? null : ingredient;
    }

    @OnlyIn(Dist.CLIENT)
    public static float getTexture(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
        return hasRecipe(stack) ? 1.0F : 0.0F;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        Ingredient ingredient = getRecipeIngredient(stack);
        if (ingredient == null) {
            return;
        }
        ItemStack[] items = ingredient.getItems();
        if (items.length == 0) {
            return;
        }
        tooltip.add(Component.translatable("tooltip.maid_restaurant.product", items[0].getHoverName())
                .withStyle(ChatFormatting.GRAY));
    }
}
