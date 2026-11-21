package com.mastermarisa.maid_restaurant.client.gui.screen;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.client.gui.widget.ImageData;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.message.UpdateRestaurantIdMessage;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;

@OnlyIn(Dist.CLIENT)
public class RestaurantManualBindingScreen extends Screen {
    private static final Minecraft MINECRAFT;
    private static final Font FONT;
    private static final ImageData CROSS_MARK;
    private static final ImageData CROSS_MARK_HOVERED;
    private static final ImageData TICK_MARK;
    private static final ImageData TICK_MARK_HOVERED;
    private static final Color LINE = new Color(178, 148, 135);
    private static final Color BACKGROUND = new Color(0, 0, 0, 160);
    private static final int PANEL_WIDTH = 160;
    private static final int PANEL_HEIGHT = 60;

    private final ItemStack itemStack;
    private final Rectangle confirmBtn;
    private final Rectangle cancelBtn;
    private EditBox nameBox;

    public RestaurantManualBindingScreen(ItemStack itemStack) {
        super(Component.empty());
        this.itemStack = itemStack;
        this.confirmBtn = new Rectangle(16, 16);
        this.cancelBtn = new Rectangle(16, 16);
    }

    public static void open(ItemStack itemStack) {
        MINECRAFT.setScreen(new RestaurantManualBindingScreen(itemStack));
    }

    @Override
    protected void init() {
        super.init();
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        this.nameBox = new EditBox(FONT, centerX - 70, centerY - 5, 140, 14, Component.empty());
        this.nameBox.setMaxLength(30);
        this.nameBox.setBordered(false);
        this.nameBox.setTextColor(LINE.getRGB());
        RestaurantKey restaurant = RestaurantKey.get(itemStack);
        if (!restaurant.isEmpty()) {
            this.nameBox.setValue(restaurant.name());
        }
        this.addRenderableWidget(this.nameBox);
        this.setFocused(this.nameBox);
        this.confirmBtn.setLocation(centerX + 24, centerY + 12);
        this.cancelBtn.setLocation(centerX - 40, centerY + 12);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // 1.21.1: Screen#render already calls renderBackground(graphics, mouseX, mouseY, partialTick).
        super.render(graphics, mouseX, mouseY, partialTick);
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        graphics.fill(centerX - PANEL_WIDTH / 2, centerY - PANEL_HEIGHT / 2,
                centerX + PANEL_WIDTH / 2, centerY + PANEL_HEIGHT / 2, BACKGROUND.getRGB());

        Component title = Component.translatable("gui.maid_restaurant.bind_manual").withStyle(ChatFormatting.BOLD);
        graphics.drawString(FONT, title, centerX - FONT.width(title) / 2, centerY - 24, LINE.getRGB(), false);

        graphics.fill(this.nameBox.getX() - 2, this.nameBox.getY() + 12, this.nameBox.getX() + 142, this.nameBox.getY() + 13, LINE.getRGB());
        this.nameBox.render(graphics, mouseX, mouseY, partialTick);

        if (this.cancelBtn.contains(mouseX, mouseY)) {
            CROSS_MARK_HOVERED.render(graphics, this.cancelBtn.x, this.cancelBtn.y);
        } else {
            CROSS_MARK.render(graphics, this.cancelBtn.x, this.cancelBtn.y);
        }
        if (this.confirmBtn.contains(mouseX, mouseY)) {
            TICK_MARK_HOVERED.render(graphics, this.confirmBtn.x, this.confirmBtn.y);
        } else {
            TICK_MARK.render(graphics, this.confirmBtn.x, this.confirmBtn.y);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (this.cancelBtn.contains(mouseX, mouseY)) {
                MINECRAFT.setScreen(null);
                return true;
            }
            if (this.confirmBtn.contains(mouseX, mouseY)) {
                this.save();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_RETURN) {
            this.save();
            return true;
        }
        if (keyCode == InputConstants.KEY_ESCAPE) {
            MINECRAFT.setScreen(null);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void resize(Minecraft minecraft, int pWidth, int pHeight) {
        String text = this.nameBox != null ? this.nameBox.getValue() : "";
        super.resize(minecraft, pWidth, pHeight);
        this.nameBox.setValue(text);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void save() {
        String text = this.nameBox.getValue().trim();
        if (text.isEmpty()) {
            return;
        }
        NetworkHandler.sendToServer(new UpdateRestaurantIdMessage(text));
        MINECRAFT.setScreen(null);
    }

    static {
        MINECRAFT = Minecraft.getInstance();
        FONT = MINECRAFT.font;
        CROSS_MARK = new ImageData(MaidRestaurant.modLoc("textures/gui/cross_mark.png"), 0, 0, 16, 16, 16, 16);
        CROSS_MARK_HOVERED = new ImageData(MaidRestaurant.modLoc("textures/gui/cross_mark_hovered.png"), 0, 0, 16, 16, 16, 16);
        TICK_MARK = new ImageData(MaidRestaurant.modLoc("textures/gui/tick_mark.png"), 0, 0, 16, 16, 16, 16);
        TICK_MARK_HOVERED = new ImageData(MaidRestaurant.modLoc("textures/gui/tick_mark_hovered.png"), 0, 0, 16, 16, 16, 16);
    }
}
