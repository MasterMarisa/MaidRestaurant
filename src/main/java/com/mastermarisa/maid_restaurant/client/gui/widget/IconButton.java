package com.mastermarisa.maid_restaurant.client.gui.widget;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.awt.*;

@OnlyIn(Dist.CLIENT)
public class IconButton extends UIElement {
    private static final int BACKGROUND = 0xFF89A2F8;
    private static final int HOVERED = 0xFF545DAB;

    private final ImageData icon;
    private final Runnable action;

    public IconButton(Rectangle frame, ImageData icon, Component tooltip, Runnable action) {
        super(frame);
        this.icon = icon;
        this.action = action;
        this.tooltip.add(tooltip);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY) {
        boolean hovered = this.frame.contains(mouseX, mouseY);
        graphics.fill(this.frame.x, this.frame.y, this.frame.x + this.frame.width, this.frame.y + this.frame.height,
                hovered ? HOVERED : BACKGROUND);
        this.icon.render(graphics,
                this.frame.x + (this.frame.width - icon.width()) / 2,
                this.frame.y + (this.frame.height - icon.height()) / 2);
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
