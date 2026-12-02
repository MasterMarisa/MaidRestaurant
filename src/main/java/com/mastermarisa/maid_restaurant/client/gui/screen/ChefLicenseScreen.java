package com.mastermarisa.maid_restaurant.client.gui.screen;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.client.gui.widget.IconButton;
import com.mastermarisa.maid_restaurant.client.gui.widget.ImageData;
import com.mastermarisa.maid_restaurant.client.gui.widget.RestaurantKeySelector;
import com.mastermarisa.maid_restaurant.client.gui.widget.RestaurantSelector;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSlot;
import com.mastermarisa.maid_restaurant.data.zone.ZoneStorage;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSummary;
import com.mastermarisa.maid_restaurant.item.ChefLicenseItem;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.message.RestaurantActionMessage;
import com.mastermarisa.maid_restaurant.network.message.SelectZoneMessage;
import com.mastermarisa.maid_restaurant.utils.ClientUtil;
import net.minecraft.ChatFormatting;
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
    private static final ResourceLocation BACKGROUND = MaidRestaurant.modLoc("textures/gui/chef_license/chef_license.png");
    private static final ImageData CUBOID_ICON = new ImageData("textures/gui/chef_license/cuboid.png", 0, 0, 16, 16, 16, 16);
    private static final ImageData CUBOID_ICON_HOVERED = new ImageData("textures/gui/chef_license/cuboid_hovered.png", 0, 0, 18, 18, 18, 18);
    private static final ImageData POINTSET_ICON = new ImageData("textures/gui/chef_license/pointset.png", 0, 0, 16, 16, 16, 16);
    private static final ImageData POINTSET_ICON_HOVERED = new ImageData("textures/gui/chef_license/pointset_hovered.png", 0, 0, 18, 18, 18, 18);
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 128;
    private static final int LABEL_COLOR = 0xFFFFFFFF;
    private static final int NUMBER_COLOR = 0xFFCBD7FF;

    private record Row(ZoneSlot slot, int y) {
    }

    private static final Row[] ROWS = new Row[]{
            new Row(ZoneSlot.WORK, 50),
            new Row(ZoneSlot.STORAGE, 68),
            new Row(ZoneSlot.PREP, 86)
    };

    private final ItemStack license;
    private final List<IconButton> buttons = new ArrayList<>();
    private RestaurantKeySelector selector;
    private RestaurantSelector selector1;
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

        this.selector = new RestaurantKeySelector(new Rectangle(this.leftPos + 45, this.topPos + 13, 100, 17), 4,
                RestaurantKeySelector.defaultActions(null), RestaurantKeySelector.BLUE);
        this.selector.setCurrent(RestaurantKey.get(this.license), RestaurantKey.getOwner(this.license));
        this.selector1 = new RestaurantSelector(new Rectangle(this.leftPos + 44, this.topPos + 13, 107, 18));
        this.selector1.setCurrent(RestaurantKey.get(this.license), RestaurantKey.getOwner(this.license));

        this.buttons.clear();
        for (Row row : ROWS) {
            this.buttons.add(new IconButton(new Rectangle(0, 0, 16, 16),
                    CUBOID_ICON, CUBOID_ICON_HOVERED,
                    Component.translatable("gui.maid_restaurant.zone.select_cuboid"),
                    () -> this.select(row.slot(), SelectZoneMessage.Action.CUBOID)));
            this.buttons.add(new IconButton(new Rectangle(0, 0, 16, 16),
                    POINTSET_ICON, POINTSET_ICON_HOVERED,
                    Component.translatable("gui.maid_restaurant.zone.select_pointset"),
                    () -> this.select(row.slot(), SelectZoneMessage.Action.POINTSET)));
        }

        NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.LIST, null, ""));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.blit(BACKGROUND, this.leftPos, this.topPos, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, PANEL_WIDTH, PANEL_HEIGHT);
        super.render(graphics, mouseX, mouseY, partialTick);

        ItemStack license = this.currentLicense();
        int x = this.leftPos + 8;
        int slotWidth = 124;
        AbstractZone hovered = null;
        boolean overSelector = this.selector1.isMouseOver(mouseX, mouseY);
        for (int i = 0; i < ROWS.length; i++) {
            Row row = ROWS[i];
            int y = this.topPos + row.y();

            Component label = Component.translatable(row.slot.labelKey());
            if (ClientUtil.isChinese()) {
                label = label.copy().withStyle(ChatFormatting.BOLD);
            }
            int labelX = this.leftPos + 41 - font.width(label) / 2;
            int labelY = y + 8 - font.lineHeight / 2;
            graphics.drawString(font, label, labelX, labelY, LABEL_COLOR, false);

            AbstractZone zone = ZoneStorage.get(license, row.slot());
            if (zone != null) {
                Component value = ZoneSummary.shortSummary(zone).copy();
                labelX = this.leftPos + 96 - font.width(value) / 2;
                labelY = y + 9 - font.lineHeight / 2;
                graphics.drawString(font, value, labelX, labelY, NUMBER_COLOR, false);
            }

            IconButton cuboid = this.buttons.get(i * 2);
            IconButton pointset = this.buttons.get(i * 2 + 1);
            cuboid.frame.setLocation(this.leftPos + 134, y);
            pointset.frame.setLocation(this.leftPos + 152, y);

            if (zone != null && !overSelector
                    && mouseX >= x && mouseX < x + slotWidth
                    && mouseY >= y && mouseY < y + 16) {
                hovered = zone;
            }
        }

        this.buttons.forEach(button -> button.render(graphics, mouseX, mouseY));
        //this.selector.render(graphics, mouseX, mouseY);
        this.selector1.render(graphics, mouseX, mouseY);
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
        this.selector1.tick();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.selector1.onMouseClicked(mouseX, mouseY, button)) {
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
        if (this.selector1.onMouseScrolled(mouseX, mouseY, 0, delta)) {
            return true;
        }
        if (this.selector.onMouseScrolled(mouseX, mouseY, 0, delta)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.selector1.onMouseDragged(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.selector1.onMouseReleased(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.selector1.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (this.selector.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.selector1.charTyped(codePoint, modifiers)) {
            return true;
        }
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
