package com.mastermarisa.maid_restaurant.client.gui.screen;

import com.mastermarisa.maid_restaurant.client.gui.widget.RestaurantKeySelector;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.message.RestaurantActionMessage;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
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
    private static final Color LINE = new Color(178, 148, 135);
    private static final Color BACKGROUND = new Color(0, 0, 0, 160);
    private static final int PANEL_WIDTH = 160;
    private static final int PANEL_HEIGHT = 46;

    private final ItemStack itemStack;
    private RestaurantKeySelector selector;

    public RestaurantManualBindingScreen(ItemStack itemStack) {
        super(Component.empty());
        this.itemStack = itemStack;
    }

    public static void open(ItemStack itemStack) {
        MINECRAFT.setScreen(new RestaurantManualBindingScreen(itemStack));
    }

    @Override
    protected void init() {
        super.init();
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        this.selector = new RestaurantKeySelector(new Rectangle(centerX - 70, centerY - 5, 140, 14), 5,
                RestaurantKeySelector.defaultActions(null, () -> MINECRAFT.execute(() -> MINECRAFT.setScreen(null))));
        this.selector.setCurrent(RestaurantKey.get(this.itemStack), RestaurantKey.getOwner(this.itemStack));
        NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.LIST, null, ""));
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
        this.selector.render(graphics, mouseX, mouseY);
    }

    @Override
    public void tick() {
        super.tick();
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
        if (keyCode == InputConstants.KEY_ESCAPE) {
            MINECRAFT.setScreen(null);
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
    public boolean isPauseScreen() {
        return false;
    }

    static {
        MINECRAFT = Minecraft.getInstance();
        FONT = MINECRAFT.font;
    }
}
