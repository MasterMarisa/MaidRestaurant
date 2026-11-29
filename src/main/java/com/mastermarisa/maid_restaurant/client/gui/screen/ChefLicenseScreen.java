package com.mastermarisa.maid_restaurant.client.gui.screen;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.client.gui.widget.RestaurantKeySelector;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.inventory.container.ChefLicenseContainer;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.message.RestaurantActionMessage;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;

import java.awt.*;

@OnlyIn(Dist.CLIENT)
public class ChefLicenseScreen extends AbstractContainerScreen<ChefLicenseContainer> {
    private static final ResourceLocation backgroundImage = MaidRestaurant.modLoc("textures/gui/chef_license.png");
    private static final Component workZoneLabel = Component.translatable("gui.maid_restaurant.zone.work").withStyle(ChatFormatting.BOLD);
    private static final Component storageZoneLabel = Component.translatable("gui.maid_restaurant.zone.storage").withStyle(ChatFormatting.BOLD);
    private static final Component prepZoneLabel = Component.translatable("gui.maid_restaurant.zone.prep").withStyle(ChatFormatting.BOLD);

    private RestaurantKeySelector selector;

    public ChefLicenseScreen(ChefLicenseContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 190;
    }

    @Override
    protected void init() {
        super.init();
        this.selector = new RestaurantKeySelector(new Rectangle(this.leftPos + 43, this.topPos + 15, 90, 14), 8,
                RestaurantKeySelector.defaultActions(null), RestaurantKeySelector.BLUE);
        this.selector.setCurrent(RestaurantKey.get(this.menu.getLicense()),
                RestaurantKey.getOwner(this.menu.getLicense()));
        NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.LIST, null, ""));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float v, int i, int i1) {
        graphics.blit(backgroundImage, this.leftPos, this.topPos, 0, 0, 176, 190, 256, 256);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float pt) {
        super.render(graphics, mouseX, mouseY, pt);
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
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int width = font.width(workZoneLabel);
        graphics.drawString(font, workZoneLabel, 43 - width / 2, 42, 14737632, false);
        width = font.width(storageZoneLabel);
        graphics.drawString(font, storageZoneLabel, 88 - width / 2, 42, 14737632, false);
        width = font.width(prepZoneLabel);
        graphics.drawString(font, prepZoneLabel, 133 - width / 2, 42, 14737632, false);
    }
}
