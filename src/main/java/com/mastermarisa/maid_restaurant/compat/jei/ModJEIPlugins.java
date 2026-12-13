package com.mastermarisa.maid_restaurant.compat.jei;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.guard.CompatGuard;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
@JeiPlugin
public class ModJEIPlugins implements IModPlugin {
    private static final ResourceLocation UID = MaidRestaurant.modLoc("jei");

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        try {
            registration.addRecipes(RecipeTypes.CRAFTING, MenuTransformingRecipeMaker.createRecipes());
        } catch (Throwable throwable) {
            CompatGuard.rethrowIfFatal(throwable);
            MaidRestaurant.LOGGER.warn("Failed to register the menu transforming recipe in JEI; it will not be shown.",
                    throwable);
        }
    }

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }
}
