package com.mastermarisa.maid_restaurant.client.gui.screen;

import com.mastermarisa.maid_restaurant.client.gui.widget.IconButton;
import com.mastermarisa.maid_restaurant.client.gui.widget.ImageData;
import com.mastermarisa.maid_restaurant.client.gui.widget.IntSliderButton;
import com.mastermarisa.maid_restaurant.core.order.RestockOrderProcessor;
import com.mastermarisa.maid_restaurant.data.zone.AbstractZone;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSlot;
import com.mastermarisa.maid_restaurant.data.zone.ZoneSummary;
import com.mastermarisa.maid_restaurant.item.RestockOrderItem;
import com.mastermarisa.maid_restaurant.menu.RestockOrderContainer;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.message.SelectZoneMessage;
import com.mastermarisa.maid_restaurant.network.message.SetRestockOrderCountMessage;
import com.mastermarisa.maid_restaurant.network.message.SetRestockOrderMaxBatchMessage;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class RestockOrderScreen extends AbstractContainerScreen<RestockOrderContainer> {
    private static final Color LINE = new Color(178, 148, 135);
    private static final Color BACKGROUND = new Color(30, 24, 21, 230);
    private static final Color SLOT_BORDER = new Color(90, 74, 66);
    private static final Color SLOT_BACKGROUND = new Color(60, 49, 44);
    private static final int TOO_LARGE_COLOR = 0xFF5555;
    private static final ImageData CUBOID_ICON = new ImageData("textures/gui/chef_license/cuboid.png", 0, 0, 16, 16, 16, 16);
    private static final ImageData CUBOID_ICON_HOVERED = new ImageData("textures/gui/chef_license/cuboid_hovered.png", 0, 0, 18, 18, 18, 18);
    private static final ImageData POINTSET_ICON = new ImageData("textures/gui/chef_license/pointset.png", 0, 0, 16, 16, 16, 16);
    private static final ImageData POINTSET_ICON_HOVERED = new ImageData("textures/gui/chef_license/pointset_hovered.png", 0, 0, 18, 18, 18, 18);
    private static final int BUTTON_X = 8;
    private static final int BUTTON_Y = 34;
    private static final int SLIDER_X = 68;
    private static final int SLIDER_Y = 54;
    private static final int SLIDER_WIDTH = 88;
    private static final int SLIDER_HEIGHT = 14;

    private final List<IconButton> buttons = new ArrayList<>();
    private EditBox countBox;
    private IntSliderButton batchSlider;
    private String targetName;
    private Component zoneText = ZoneSummary.shortSummary(null);
    private boolean zoneTooLarge;

    public RestockOrderScreen(RestockOrderContainer container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 180;
    }

    @Override
    protected void init() {
        super.init();
        this.countBox = new EditBox(this.font, this.leftPos + 92, this.topPos + 37, 64, 14, Component.empty());
        this.countBox.setMaxLength(4);
        this.countBox.setBordered(false);
        this.countBox.setTextColor(LINE.getRGB());
        this.countBox.setFilter(text -> text.isEmpty() || text.chars().allMatch(Character::isDigit));
        this.countBox.setValue(String.valueOf(RestockOrderItem.getCount(this.menu.getOrder())));
        this.addRenderableWidget(this.countBox);

        this.batchSlider = new IntSliderButton(this.leftPos + SLIDER_X, this.topPos + SLIDER_Y,
                SLIDER_WIDTH, SLIDER_HEIGHT, 0, RestockOrderProcessor.MAX_BATCH,
                RestockOrderItem.getMaxBatch(this.menu.getOrder()),
                value -> Component.translatable("gui.maid_restaurant.max_batch", RestockOrderItem.describeMaxBatch(value)),
                value -> NetworkHandler.sendToServer(new SetRestockOrderMaxBatchMessage(value)));
        this.addRenderableWidget(this.batchSlider);

        this.buttons.clear();
        int y = this.topPos + BUTTON_Y;
        this.buttons.add(new IconButton(new Rectangle(this.leftPos + BUTTON_X, y, 16, 16),
                CUBOID_ICON, CUBOID_ICON_HOVERED,
                Component.translatable("gui.maid_restaurant.zone.select_cuboid"),
                () -> this.select(SelectZoneMessage.Action.CUBOID)));
        this.buttons.add(new IconButton(new Rectangle(this.leftPos + BUTTON_X + 18, y, 16, 16),
                POINTSET_ICON, POINTSET_ICON_HOVERED,
                Component.translatable("gui.maid_restaurant.zone.select_pointset"),
                () -> this.select(SelectZoneMessage.Action.POINTSET)));
        this.refreshTarget();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (IconButton iconButton : this.buttons) {
            if (iconButton.onMouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        if (this.countBox.isFocused() && !this.countBox.isHovered()) {
            this.sendCount();
            this.countBox.setFocused(false);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.batchSlider != null && this.getFocused() == this.batchSlider) {
            return this.batchSlider.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!this.countBox.isFocused()) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_ESCAPE) {
            this.countBox.setFocused(false);
            this.sendCount();
            return true;
        }
        return this.countBox.keyPressed(keyCode, scanCode, modifiers);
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

        this.renderSlotFrame(graphics, 68, 34);
        graphics.fill(this.leftPos + 91, this.topPos + 47, this.leftPos + 156, this.topPos + 48, LINE.getRGB());

        for (int si = 0; si < 3; ++si)
            for (int sj = 0; sj < 9; ++sj)
                this.renderSlotFrame(graphics, 8 + sj * 18, 98 + si * 18);
        for (int si = 0; si < 9; ++si)
            this.renderSlotFrame(graphics, 8 + si * 18, 156);

        this.buttons.forEach(button -> button.render(graphics, mouseX, mouseY));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, Component.translatable("gui.maid_restaurant.restock_order").withStyle(ChatFormatting.BOLD), 8, 6, LINE.getRGB(), false);
        graphics.drawString(this.font, Component.translatable("gui.maid_restaurant.area"), 8, 20, LINE.getRGB(), false);
        graphics.drawString(this.font, Component.translatable("gui.maid_restaurant.recipe"), 68, 20, LINE.getRGB(), false);
        graphics.drawString(this.font, Component.translatable("gui.maid_restaurant.amount"), 92, 20, LINE.getRGB(), false);
        graphics.drawString(this.font, this.zoneText, 8, 58,
                this.zoneTooLarge ? TOO_LARGE_COLOR : LINE.getRGB(), false);
        if (this.targetName != null) {
            graphics.drawString(this.font, Component.translatable("gui.maid_restaurant.target", this.targetName), 8, 84, LINE.getRGB(), false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.countBox.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
        this.buttons.forEach(button -> button.tryRenderTooltip(graphics, mouseX, mouseY));
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int mouseButton, ClickType type) {
        super.slotClicked(slot, slotId, mouseButton, type);
        if (slotId == RestockOrderItem.SLOT_RECIPE || type == ClickType.QUICK_MOVE || type == ClickType.SWAP) {
            this.refreshTarget();
        }
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        String text = this.countBox != null ? this.countBox.getValue() : "";
        int batch = this.batchSlider != null ? this.batchSlider.getIntValue() : -1;
        super.resize(minecraft, width, height);
        this.countBox.setValue(text);
        if (batch >= 0) {
            this.batchSlider.setIntValue(batch);
        }
    }

    private void renderSlotFrame(GuiGraphics graphics, int x, int y) {
        graphics.fill(this.leftPos + x - 1, this.topPos + y - 1, this.leftPos + x + 17, this.topPos + y + 17, SLOT_BORDER.getRGB());
        graphics.fill(this.leftPos + x, this.topPos + y, this.leftPos + x + 16, this.topPos + y + 16, SLOT_BACKGROUND.getRGB());
    }

    private void sendCount() {
        int count = 0;
        try {
            count = Integer.parseInt(this.countBox.getValue());
        } catch (NumberFormatException ignored) {
        }
        NetworkHandler.sendToServer(new SetRestockOrderCountMessage(count));
    }

    private void select(SelectZoneMessage.Action action) {
        NetworkHandler.sendToServer(new SelectZoneMessage(ZoneSlot.AREA, action));
        this.onClose();
    }

    private void refreshTarget() {
        ItemStack order = this.menu.getOrder();
        ItemStack target = RestockOrderItem.getTarget(order);
        this.targetName = target != null ? target.getHoverName().getString() : null;
        AbstractZone zone = RestockOrderItem.getZone(order);
        this.zoneText = ZoneSummary.shortSummary(zone);
        this.zoneTooLarge = zone != null && zone.size() > RestockOrderProcessor.MAX_VOLUME;
    }
}
