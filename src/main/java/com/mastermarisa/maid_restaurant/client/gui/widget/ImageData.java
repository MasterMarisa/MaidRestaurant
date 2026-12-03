package com.mastermarisa.maid_restaurant.client.gui.widget;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public record ImageData(ResourceLocation location, int u, int v, int width, int height, int textureWidth, int textureHeight) {
    public ImageData(String path, int u, int v, int width, int height, int textureWidth, int textureHeight) {
        this(MaidRestaurant.modLoc(path), u, v, width, height, textureWidth, textureHeight);
    }

    public static ImageData gui(String path, int u, int v, int width, int height, int textureWidth, int textureHeight) {
        return new ImageData(MaidRestaurant.modLoc("textures/gui/" + path), u, v, width, height, textureWidth, textureHeight);
    }

    public void render(GuiGraphics graphics, int x, int y) {
        graphics.blit(location, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    public void renderCentered(GuiGraphics graphics, int x, int y) {
        graphics.blit(location, x - width / 2, y - height / 2, u, v, width, height, textureWidth, textureHeight);
    }
}
