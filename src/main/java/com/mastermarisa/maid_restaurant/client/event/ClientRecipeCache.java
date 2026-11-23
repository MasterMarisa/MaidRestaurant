package com.mastermarisa.maid_restaurant.client.event;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.recipe.RecipeCacheBuilder;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ClientRecipeCache {
    private ClientRecipeCache() {
    }

    public static void apply(byte[] data) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.hasSingleplayerServer()) {
            return;
        }

        try {
            RecipeCacheBuilder.applySnapshot(data);
        } catch (Exception exception) {
            MaidRestaurant.LOGGER.error("Failed to apply recipe cache snapshot", exception);
        }
    }
}
