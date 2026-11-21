package com.mastermarisa.maid_restaurant.client.gui.screen;

import com.mastermarisa.maid_restaurant.blockentity.RestaurantCoreBlockEntity;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.inventory.container.RestaurantCoreContainer;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.message.SetCoreRestaurantMessage;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;

@OnlyIn(Dist.CLIENT)
public class RestaurantCoreScreen extends AbstractContainerScreen<RestaurantCoreContainer> {
    private static final Color LINE = new Color(178, 148, 135);
    private static final Color BACKGROUND = new Color(30, 24, 21, 230);
    private static final Color SLOT_BORDER = new Color(90, 74, 66);
    private static final Color SLOT_BACKGROUND = new Color(60, 49, 44);

    private EditBox restaurantBox;

    public RestaurantCoreScreen(RestaurantCoreContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = 220;
        this.imageHeight = 200;
    }

    @Override
    protected void init() {
        super.init();
        this.restaurantBox = new EditBox(this.font, this.leftPos + 48, this.topPos + 7, 132, 14, Component.empty());
        this.restaurantBox.setMaxLength(30);
        this.restaurantBox.setBordered(false);
        this.restaurantBox.setTextColor(LINE.getRGB());
        this.restaurantBox.setValue(getRestaurantName());
        this.addRenderableWidget(this.restaurantBox);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.syncRestaurantName();
        super.render(graphics, mouseX, mouseY, partialTick);
        this.restaurantBox.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.restaurantBox.isFocused() && !this.restaurantBox.isHovered()) {
            this.sendRestaurant();
            this.restaurantBox.setFocused(false);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!this.restaurantBox.isFocused()) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_ESCAPE) {
            this.restaurantBox.setFocused(false);
            this.sendRestaurant();
            return true;
        }
        return this.restaurantBox.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // 1.21.1: AbstractContainerScreen#renderBackground already dims the world and calls this hook,
        // calling it again here would recurse.
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, BACKGROUND.getRGB());
        graphics.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + 1, LINE.getRGB());
        graphics.fill(this.leftPos, this.topPos + this.imageHeight - 1, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, LINE.getRGB());
        graphics.fill(this.leftPos, this.topPos, this.leftPos + 1, this.topPos + this.imageHeight, LINE.getRGB());
        graphics.fill(this.leftPos + this.imageWidth - 1, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, LINE.getRGB());

        graphics.fill(this.leftPos + 47, this.topPos + 17, this.leftPos + 181, this.topPos + 18, LINE.getRGB());

        for (int i = 0; i < RestaurantCoreBlockEntity.SLOT_COUNT; i++) {
            this.renderSlotFrame(graphics, 70 + (i % 4) * 20, 30 + (i / 4) * 20);
        }
        for (int si = 0; si < 3; ++si)
            for (int sj = 0; sj < 9; ++sj)
                this.renderSlotFrame(graphics, 29 + sj * 18, 108 + si * 18);
        for (int si = 0; si < 9; ++si)
            this.renderSlotFrame(graphics, 29 + si * 18, 166);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, Component.translatable("gui.maid_restaurant.restaurant_name"), 8, 7, LINE.getRGB(), false);
        Component label = Component.translatable("gui.maid_restaurant.special_orders").withStyle(ChatFormatting.BOLD);
        graphics.drawString(this.font, label, 70 + (78 - this.font.width(label)) / 2, 20, LINE.getRGB(), false);
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        String text = this.restaurantBox != null ? this.restaurantBox.getValue() : "";
        super.resize(minecraft, width, height);
        this.restaurantBox.setValue(text);
    }

    private String getRestaurantName() {
        RestaurantCoreBlockEntity blockEntity = this.menu.getBlockEntity();
        RestaurantKey restaurant = blockEntity != null ? blockEntity.getRestaurant() : null;
        return restaurant != null ? restaurant.name() : "";
    }

    private void syncRestaurantName() {
        if (this.restaurantBox == null || this.restaurantBox.isFocused()) {
            return;
        }
        String name = this.getRestaurantName();
        if (!name.equals(this.restaurantBox.getValue())) {
            this.restaurantBox.setValue(name);
        }
    }

    private void sendRestaurant() {
        NetworkHandler.sendToServer(new SetCoreRestaurantMessage(this.menu.getPos(), this.restaurantBox.getValue().trim()));
    }

    private void renderSlotFrame(GuiGraphics graphics, int x, int y) {
        graphics.fill(this.leftPos + x - 1, this.topPos + y - 1, this.leftPos + x + 17, this.topPos + y + 17, SLOT_BORDER.getRGB());
        graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + 16, this.topPos + y + 16, SLOT_BACKGROUND.getRGB());
    }
}
