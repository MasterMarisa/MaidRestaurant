package com.mastermarisa.maid_restaurant.client.gui.screen;

import com.mastermarisa.maid_restaurant.client.gui.widget.RestaurantKeySelector;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.item.WaiterLicenseItem;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.message.RestaurantActionMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;

@OnlyIn(Dist.CLIENT)
public class WaiterLicenseScreen extends ModScreen {
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 190;

    private final ItemStack license;
    private RestaurantKeySelector selector;
    private int leftPos;
    private int topPos;

    public WaiterLicenseScreen(ItemStack license) {
        super(Component.empty());
        this.license = license;
    }

    public static void open(ItemStack license) {
        Minecraft.getInstance().setScreen(new WaiterLicenseScreen(license));
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - PANEL_WIDTH) / 2;
        this.topPos = (this.height - PANEL_HEIGHT) / 2;
        this.selector = new RestaurantKeySelector(new Rectangle(this.leftPos + 43, this.topPos + 15, 90, 14), 8,
                RestaurantKeySelector.defaultActions(null));
        this.selector.setCurrent(RestaurantKey.get(this.currentLicense()), RestaurantKey.getOwner(this.currentLicense()));
        NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.LIST, null, ""));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // 1.21.1: Screen#render already calls renderBackground(graphics, mouseX, mouseY, partialTick).
        super.render(graphics, mouseX, mouseY, partialTick);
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

    private ItemStack currentLicense() {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return this.license;
        }
        ItemStack held = player.getMainHandItem();
        return held.getItem() instanceof WaiterLicenseItem ? held : this.license;
    }
}
