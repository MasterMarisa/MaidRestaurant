package com.mastermarisa.maid_restaurant.crafting.serializer;

import com.mastermarisa.maid_restaurant.crafting.recipe.MenuTransformingRecipe;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;


/**
 * 1.21.1 recipe serialisers are codec based: {@link #codec()} handles the json/data-pack form and
 * {@link #streamCodec()} the network form.
 */
public class MenuTransformingRecipeSerializer implements RecipeSerializer<MenuTransformingRecipe> {
    private static final MapCodec<MenuTransformingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(MenuTransformingRecipe::getGroup),
            CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC)
                    .forGetter(MenuTransformingRecipe::category),
            ItemStack.STRICT_CODEC.fieldOf("result")
                    .forGetter(recipe -> recipe.getResultItem(RegistryAccess.EMPTY)),
            Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients")
                    .flatXmap(ingredients -> {
                        Ingredient[] array = ingredients.toArray(Ingredient[]::new);
                        if (array.length == 0) {
                            return DataResult.error(() -> "No ingredients for menu transforming recipe");
                        }
                        return array.length > 3 * 3
                                ? DataResult.error(() -> "Too many ingredients for menu transforming recipe")
                                : DataResult.success(NonNullList.of(Ingredient.EMPTY, array));
                    }, DataResult::success)
                    .forGetter(MenuTransformingRecipe::getIngredients)
    ).apply(instance, MenuTransformingRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, MenuTransformingRecipe> STREAM_CODEC = StreamCodec.of(
            MenuTransformingRecipeSerializer::encode, MenuTransformingRecipeSerializer::decode);

    @Override
    public MapCodec<MenuTransformingRecipe> codec() {
        return CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, MenuTransformingRecipe> streamCodec() {
        return STREAM_CODEC;
    }

    private static MenuTransformingRecipe decode(RegistryFriendlyByteBuf buffer) {
        String group = buffer.readUtf();
        CraftingBookCategory category = buffer.readEnum(CraftingBookCategory.class);
        int size = buffer.readVarInt();
        NonNullList<Ingredient> ingredients = NonNullList.withSize(size, Ingredient.EMPTY);
        ingredients.replaceAll(ignored -> Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
        ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
        return new MenuTransformingRecipe(group, category, result, ingredients);
    }

    private static void encode(RegistryFriendlyByteBuf buffer, MenuTransformingRecipe recipe) {
        buffer.writeUtf(recipe.getGroup());
        buffer.writeEnum(recipe.category());
        buffer.writeVarInt(recipe.getIngredients().size());
        for (Ingredient ingredient : recipe.getIngredients()) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
        }
        ItemStack.STREAM_CODEC.encode(buffer, recipe.getResultItem(RegistryAccess.EMPTY));
    }
}
