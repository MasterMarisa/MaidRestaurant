package com.mastermarisa.maid_restaurant.client.gui.screen;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.client.gui.widget.IconButton;
import com.mastermarisa.maid_restaurant.client.gui.widget.ImageData;
import com.mastermarisa.maid_restaurant.client.gui.widget.RestaurantKeySelector;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSlot;
import com.mastermarisa.maid_restaurant.data.zone.ZoneStorage;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSummary;
import com.mastermarisa.maid_restaurant.item.ChefLicenseItem;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.message.RestaurantActionMessage;
import com.mastermarisa.maid_restaurant.network.message.SelectZoneMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class ChefLicenseScreen extends ModScreen {
    private static final ResourceLocation BACKGROUND = MaidRestaurant.modLoc("textures/gui/chef_license.png");
    private static final ImageData CUBOID_ICON = new ImageData("textures/gui/cuboid.png", 0, 0, 16, 16, 16, 16);
    private static final ImageData POINTSET_ICON = new ImageData("textures/gui/pointset.png", 0, 0, 16, 16, 16, 16);
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 98;
    private static final int LABEL_COLOR = 0xFF3A477D;
    private static final int VALUE_COLOR = 0xFF3A477D;
    private static final int LABEL_GAP = 6;
    private static final int VALUE_GAP = 8;
    private static final int BUTTONS_WIDTH = 34;

    private record Row(ZoneSlot slot, int y) {
    }

    private static final Row[] ROWS = new Row[]{
            new Row(ZoneSlot.WORK, 38),
            new Row(ZoneSlot.STORAGE, 56),
            new Row(ZoneSlot.PREP, 74)
    };

    private final ItemStack license;
    private final List<IconButton> buttons = new ArrayList<>();
    private RestaurantKeySelector selector;
    private int leftPos;
    private int topPos;

    public ChefLicenseScreen(ItemStack license) {
        super(Component.empty());
        this.license = license;
    }

    public static void open(ItemStack license) {
        Minecraft.getInstance().setScreen(new ChefLicenseScreen(license));
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - PANEL_WIDTH) / 2;
        this.topPos = (this.height - PANEL_HEIGHT) / 2;

        this.selector = new RestaurantKeySelector(new Rectangle(this.leftPos + 43, this.topPos + 15, 90, 14), 8,
                RestaurantKeySelector.defaultActions(null), RestaurantKeySelector.BLUE);
        this.selector.setCurrent(RestaurantKey.get(this.license), RestaurantKey.getOwner(this.license));

        this.buttons.clear();
        for (Row row : ROWS) {
            this.buttons.add(new IconButton(new Rectangle(0, 0, 16, 16), CUBOID_ICON,
                    Component.translatable("gui.maid_restaurant.zone.select_cuboid"),
                    () -> this.select(row.slot(), SelectZoneMessage.Action.CUBOID)));
            this.buttons.add(new IconButton(new Rectangle(0, 0, 16, 16), POINTSET_ICON,
                    Component.translatable("gui.maid_restaurant.zone.select_pointset"),
                    () -> this.select(row.slot(), SelectZoneMessage.Action.POINTSET)));
        }

        NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.LIST, null, ""));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.blit(BACKGROUND, this.leftPos, this.topPos, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, 256, 256);
        super.render(graphics, mouseX, mouseY, partialTick);

        ItemStack license = this.currentLicense();
        int labelWidth = 0;
        int valueWidth = 0;
        for (Row row : ROWS) {
            labelWidth = Math.max(labelWidth, this.font.width(Component.translatable(row.slot().labelKey())));
            valueWidth = Math.max(valueWidth, this.font.width(ZoneSummary.shortSummary(ZoneStorage.get(license, row.slot()))));
        }
        int contentWidth = labelWidth + LABEL_GAP + BUTTONS_WIDTH + VALUE_GAP + valueWidth;
        int startX = this.leftPos + (PANEL_WIDTH - contentWidth) / 2;
        int buttonX = startX + labelWidth + LABEL_GAP;
        int valueX = buttonX + BUTTONS_WIDTH + VALUE_GAP;

        AbstractZone hovered = null;
        boolean overSelector = this.selector.isMouseOver(mouseX, mouseY);
        for (int i = 0; i < ROWS.length; i++) {
            Row row = ROWS[i];
            int y = this.topPos + row.y();
            graphics.drawString(this.font, Component.translatable(row.slot().labelKey()), startX, y + 4, LABEL_COLOR, false);

            AbstractZone zone = ZoneStorage.get(license, row.slot());
            Component value = ZoneSummary.shortSummary(zone);
            graphics.drawString(this.font, value, valueX + (valueWidth - this.font.width(value)) / 2,
                    y + 4, VALUE_COLOR, false);

            IconButton cuboid = this.buttons.get(i * 2);
            IconButton pointset = this.buttons.get(i * 2 + 1);
            cuboid.setMinX(buttonX);
            cuboid.setMinY(y);
            pointset.setMinX(buttonX + 18);
            pointset.setMinY(y);

            if (zone != null && !overSelector
                    && mouseX >= valueX && mouseX < valueX + valueWidth
                    && mouseY >= y && mouseY < y + 16) {
                hovered = zone;
            }
        }

        this.buttons.forEach(button -> button.render(graphics, mouseX, mouseY));
        this.selector.render(graphics, mouseX, mouseY);
        if (!overSelector) {
            this.buttons.forEach(button -> button.tryRenderTooltip(graphics, mouseX, mouseY));
        }
        if (hovered != null) {
            graphics.renderTooltip(this.font, ZoneSummary.fullSummary(hovered), mouseX, mouseY);
        }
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
        for (IconButton iconButton : this.buttons) {
            if (iconButton.onMouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.selector.onMouseScrolled(mouseX, mouseY, 0, delta)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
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

    private void select(ZoneSlot slot, SelectZoneMessage.Action action) {
        NetworkHandler.sendToServer(new SelectZoneMessage(slot, action));
        this.onClose();
    }

    private ItemStack currentLicense() {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return this.license;
        }
        ItemStack held = player.getMainHandItem();
        return held.getItem() instanceof ChefLicenseItem ? held : this.license;
    }
}
