package com.mastermarisa.maid_restaurant.client.gui.screen;

import com.mastermarisa.maid_restaurant.blockentity.RestaurantCoreBlockEntity;
import com.mastermarisa.maid_restaurant.client.gui.widget.RestaurantKeySelector;
import com.mastermarisa.maid_restaurant.inventory.container.RestaurantCoreContainer;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.message.RestaurantActionMessage;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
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

    private RestaurantKeySelector selector;

    public RestaurantCoreScreen(RestaurantCoreContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = 220;
        this.imageHeight = 200;
    }

    @Override
    protected void init() {
        super.init();
        this.selector = new RestaurantKeySelector(new Rectangle(this.leftPos + 54, this.topPos + 4, 112, 14), 8,
                RestaurantKeySelector.defaultActions(this.menu.getPos()));
        this.syncSelector();
        NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.LIST, null, ""));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.syncSelector();
        super.render(graphics, mouseX, mouseY, partialTick);
        this.selector.render(graphics, mouseX, mouseY);
        if (!this.selector.isMouseOver(mouseX, mouseY)) {
            this.renderTooltip(graphics, mouseX, mouseY);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.selector.tick();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.selector.onMouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.selector.onMouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.selector.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.selector.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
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

        for (int i = 0; i < RestaurantCoreBlockEntity.SLOT_COUNT; i++) {
            this.renderSlotFrame(graphics, 70 + (i % 4) * 21, 38 + (i / 4) * 21);
        }
        for (int si = 0; si < 3; ++si)
            for (int sj = 0; sj < 9; ++sj)
                this.renderSlotFrame(graphics, 22 + sj * 20, 112 + si * 20);
        for (int si = 0; si < 9; ++si)
            this.renderSlotFrame(graphics, 22 + si * 20, 174);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, Component.translatable("gui.maid_restaurant.restaurant_name"), 8, 7, LINE.getRGB(), false);
        Component label = Component.translatable("gui.maid_restaurant.special_orders").withStyle(ChatFormatting.BOLD);
        graphics.drawString(this.font, label, 70 + (79 - this.font.width(label)) / 2, 24, LINE.getRGB(), false);
    }

    private void renderSlotFrame(GuiGraphics graphics, int x, int y) {
        graphics.fill(this.leftPos + x - 1, this.topPos + y - 1, this.leftPos + x + 17, this.topPos + y + 17, SLOT_BORDER.getRGB());
        graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + 16, this.topPos + y + 16, SLOT_BACKGROUND.getRGB());
    }

    private void syncSelector() {
        RestaurantCoreBlockEntity blockEntity = this.menu.getBlockEntity();
        this.selector.setCurrent(blockEntity != null ? blockEntity.getRestaurant() : null,
                blockEntity != null ? blockEntity.getOwner() : null);
    }
}
