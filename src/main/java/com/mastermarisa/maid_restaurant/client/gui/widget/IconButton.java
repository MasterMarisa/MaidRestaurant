package com.mastermarisa.maid_restaurant.client.gui.widget;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.awt.*;

@OnlyIn(Dist.CLIENT)
public class IconButton extends UIElement {
    private final ImageData icon;
    private final ImageData hoveredIcon;
    private final Runnable action;

    public IconButton(Rectangle frame, ImageData icon, ImageData hoveredIcon, Component tooltip, Runnable action) {
        super(frame);
        this.icon = icon;
        this.hoveredIcon = hoveredIcon;
        this.action = action;
        this.tooltip.add(tooltip);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY) {
        boolean hovered = this.frame.contains(mouseX, mouseY);
        ImageData image = hovered ? hoveredIcon : icon;
        image.render(graphics,
                this.frame.x + (this.frame.width - image.width()) / 2,
                this.frame.y + (this.frame.height - image.height()) / 2);
    }

    @Override
    public boolean onMouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.frame.contains(mouseX, mouseY)) {
            this.action.run();
            return true;
        }
        return false;
    }
}
