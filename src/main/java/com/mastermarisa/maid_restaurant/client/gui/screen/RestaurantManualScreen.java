package com.mastermarisa.maid_restaurant.client.gui.screen;

import com.mastermarisa.maid_restaurant.client.gui.widget.ImageData;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantOrderInfo;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.message.CancelRestaurantOrderMessage;
import com.mastermarisa.maid_restaurant.network.message.RequestRestaurantOrdersMessage;
import com.mastermarisa.maid_restaurant.network.message.RestaurantOrdersMessage;
import com.mastermarisa.maid_restaurant.network.message.UnsubscribeRestaurantOrdersMessage;
import com.mastermarisa.maid_restaurant.utils.ClientUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public class RestaurantManualScreen extends ModScreen {
    private static final ImageData CROSS_MARK;
    private static final ImageData CROSS_MARK_HOVERED;

    private static final Color LINE = new Color(178, 148, 135);
    private static final Color BACKGROUND = new Color(0, 0, 0, 160);
    private static final Color TAB_ACTIVE = new Color(90, 72, 64);
    private static final Color TAB_INACTIVE = new Color(48, 40, 36);
    private static final Color TAB_HOVERED = new Color(66, 55, 50);
    private static final Color HIGHLIGHT = new Color(255, 255, 255, 32);
    private static final Color CLAIMED = new Color(214, 178, 84);
    private static final Color GRAY = new Color(120, 120, 120);

    private static final int PANEL_WIDTH = 220;
    private static final int PANEL_HEIGHT = 186;
    private static final int ROW_HEIGHT = 20;
    private static final int CANCEL_SIZE = 12;
    private static final int PAGE_COOKING = 0;
    private static final int PAGE_SERVING = 1;
    private static int requestCounter;

    private final RestaurantKey restaurant;
    private final String ownerName;
    private final boolean owner;
    private final Rectangle cookingTab;
    private final Rectangle servingTab;
    private final Rectangle listArea;

    private List<RestaurantOrderInfo> cooking;
    private List<RestaurantOrderInfo> serving;
    private int page;
    private float scrollOffset;
    private int pendingRequest;

    public RestaurantManualScreen(ItemStack itemStack) {
        super(Component.empty());
        this.restaurant = RestaurantKey.get(itemStack);
        this.ownerName = RestaurantKey.getOwnerName(itemStack);
        UUID owner = RestaurantKey.getOwner(itemStack);
        this.owner = !this.restaurant.isEmpty() && owner != null && ClientUtil.isLocalPlayer(owner);
        this.cooking = new ArrayList<>();
        this.serving = new ArrayList<>();
        this.cookingTab = new Rectangle(66, 16);
        this.servingTab = new Rectangle(66, 16);
        this.listArea = new Rectangle(PANEL_WIDTH - 16, PANEL_HEIGHT - 48);
    }

    public static void open(ItemStack itemStack) {
        Minecraft.getInstance().setScreen(new RestaurantManualScreen(itemStack));
    }

    public static void accept(RestaurantOrdersMessage message) {
        if (Minecraft.getInstance().screen instanceof RestaurantManualScreen screen
                && screen.restaurant.equals(message.restaurant())) {
            if (message.requestId() != 0 && message.requestId() != screen.pendingRequest) {
                return;
            }
            if (message.requestId() != 0) {
                screen.pendingRequest = 0;
            }
            screen.cooking = message.cooking();
            screen.serving = message.serving();
            screen.clampScroll();
        }
    }

    @Override
    protected void init() {
        super.init();
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        this.cookingTab.setLocation(left + 8, top + 20);
        this.servingTab.setLocation(left + 80, top + 20);
        this.listArea.setLocation(left + 8, top + 40);
        this.pendingRequest = ++this.requestCounter;
        NetworkHandler.sendToServer(new RequestRestaurantOrdersMessage(this.pendingRequest));
    }

    @Override
    public void removed() {
        if (Minecraft.getInstance().getConnection() != null) {
            NetworkHandler.sendToServer(new UnsubscribeRestaurantOrdersMessage());
        }
        super.removed();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // 1.21.1: Screen#render already calls renderBackground(graphics, mouseX, mouseY, partialTick).
        super.render(graphics, mouseX, mouseY, partialTick);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, BACKGROUND.getRGB());
        graphics.fill(left, top, left + PANEL_WIDTH, top + 1, LINE.getRGB());
        graphics.fill(left, top + PANEL_HEIGHT - 1, left + PANEL_WIDTH, top + PANEL_HEIGHT, LINE.getRGB());
        graphics.fill(left, top, left + 1, top + PANEL_HEIGHT, LINE.getRGB());
        graphics.fill(left + PANEL_WIDTH - 1, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, LINE.getRGB());

        graphics.drawString(this.font, this.restaurant.name(), left + 8, top + 6, LINE.getRGB(), false);
        if (!this.ownerName.isEmpty()) {
            graphics.drawString(this.font, this.ownerName, left + PANEL_WIDTH - 8 - this.font.width(this.ownerName),
                    top + 6, GRAY.getRGB(), false);
        }

        this.renderTab(graphics, this.cookingTab, Component.translatable("gui.maid_restaurant.tab.cooking"), this.page == PAGE_COOKING, mouseX, mouseY);
        this.renderTab(graphics, this.servingTab, Component.translatable("gui.maid_restaurant.tab.serving"), this.page == PAGE_SERVING, mouseX, mouseY);

        List<RestaurantOrderInfo> orders = this.currentOrders();
        int hoveredIndex = this.hoveredRow(mouseX, mouseY);
        graphics.enableScissor(this.listArea.x, this.listArea.y, this.listArea.x + this.listArea.width, this.listArea.y + this.listArea.height);
        if (orders.isEmpty()) {
            Component empty = Component.translatable("gui.maid_restaurant.no_orders");
            graphics.drawString(this.font, empty, this.listArea.x + (this.listArea.width - this.font.width(empty)) / 2,
                    this.listArea.y + this.listArea.height / 2 - 4, GRAY.getRGB(), false);
        } else {
            for (int i = 0; i < orders.size(); i++) {
                int rowY = this.listArea.y + i * ROW_HEIGHT - (int) this.scrollOffset;
                if (rowY + ROW_HEIGHT <= this.listArea.y || rowY >= this.listArea.y + this.listArea.height) {
                    continue;
                }
                this.renderRow(graphics, orders.get(i), rowY, mouseX, mouseY, hoveredIndex == i);
            }
        }
        graphics.disableScissor();

        if (hoveredIndex >= 0) {
            this.renderRowTooltip(graphics, orders.get(hoveredIndex), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (this.cookingTab.contains(mouseX, mouseY)) {
                this.page = PAGE_COOKING;
                this.scrollOffset = 0;
                return true;
            }
            if (this.servingTab.contains(mouseX, mouseY)) {
                this.page = PAGE_SERVING;
                this.scrollOffset = 0;
                return true;
            }
            if (this.owner) {
                int index = this.hoveredRow(mouseX, mouseY);
                if (index >= 0) {
                    List<RestaurantOrderInfo> orders = this.currentOrders();
                    int rowY = this.listArea.y + index * ROW_HEIGHT - (int) this.scrollOffset;
                    if (this.cancelFrame(rowY).contains(mouseX, mouseY)) {
                        NetworkHandler.sendToServer(new CancelRestaurantOrderMessage(
                                this.page == PAGE_COOKING, orders.get(index).id()));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.listArea.contains(mouseX, mouseY)) {
            this.scrollOffset -= (float) scrollY * ROW_HEIGHT;
            this.clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void renderTab(GuiGraphics graphics, Rectangle tab, Component label, boolean selected, int mouseX, int mouseY) {
        int color = selected ? TAB_ACTIVE.getRGB() : tab.contains(mouseX, mouseY) ? TAB_HOVERED.getRGB() : TAB_INACTIVE.getRGB();
        graphics.fill(tab.x, tab.y, tab.x + tab.width, tab.y + tab.height, color);
        if (selected) {
            graphics.fill(tab.x, tab.y + tab.height - 1, tab.x + tab.width, tab.y + tab.height, LINE.getRGB());
        }
        graphics.drawString(this.font, label, tab.x + (tab.width - this.font.width(label)) / 2, tab.y + 4, LINE.getRGB(), false);
    }

    private void renderRow(GuiGraphics graphics, RestaurantOrderInfo info, int rowY, int mouseX, int mouseY, boolean hovered) {
        int x = this.listArea.x;
        int width = this.listArea.width;
        if (hovered) {
            graphics.fill(x, rowY, x + width, rowY + ROW_HEIGHT - 2, HIGHLIGHT.getRGB());
        }
        ItemStack dish = getDish(info);
        if (!dish.isEmpty()) {
            graphics.renderItem(dish, x + 2, rowY + 1);
        }
        Component name = dish.isEmpty() ? Component.translatable("gui.maid_restaurant.unknown_dish") : dish.getHoverName();
        graphics.drawString(this.font, name, x + 22, rowY + 5, LINE.getRGB(), false);
        graphics.drawString(this.font, Component.literal("x%d".formatted(info.count())), x + 120, rowY + 5, LINE.getRGB(), false);
        Component status = Component.translatable(info.claimed() ? "gui.maid_restaurant.status.claimed" : "gui.maid_restaurant.status.queued");
        graphics.drawString(this.font, status, x + 146, rowY + 5, info.claimed() ? CLAIMED.getRGB() : GRAY.getRGB(), false);
        if (this.owner) {
            Rectangle frame = this.cancelFrame(rowY);
            if (frame.contains(mouseX, mouseY)) {
                CROSS_MARK_HOVERED.render(graphics, frame.x, frame.y);
            } else {
                CROSS_MARK.render(graphics, frame.x, frame.y);
            }
        }
    }

    private void renderRowTooltip(GuiGraphics graphics, RestaurantOrderInfo info, int mouseX, int mouseY) {
        List<Component> tooltip = new ArrayList<>();
        ItemStack dish = getDish(info);
        tooltip.add(dish.isEmpty() ? Component.translatable("gui.maid_restaurant.unknown_dish") : dish.getHoverName());
        tooltip.add(Component.literal("x%d".formatted(info.count())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(info.claimed() ? "gui.maid_restaurant.status.claimed" : "gui.maid_restaurant.status.queued").withStyle(ChatFormatting.GRAY));
        if (this.page == PAGE_SERVING) {
            tooltip.add(Component.translatable("gui.maid_restaurant.serving_targets", info.targets()).withStyle(ChatFormatting.GRAY));
        }
        if (this.owner) {
            tooltip.add(Component.translatable("gui.maid_restaurant.click_cross_to_cancel").withStyle(ChatFormatting.DARK_GRAY));
        }
        graphics.renderComponentTooltip(this.font, tooltip, mouseX, mouseY);
    }

    private Rectangle cancelFrame(int rowY) {
        return new Rectangle(this.listArea.x + this.listArea.width - CANCEL_SIZE - 4, rowY + 3, CANCEL_SIZE, CANCEL_SIZE);
    }

    private int hoveredRow(double mouseX, double mouseY) {
        if (!this.listArea.contains(mouseX, mouseY)) {
            return -1;
        }
        List<RestaurantOrderInfo> orders = this.currentOrders();
        int index = (int) ((mouseY - this.listArea.y + this.scrollOffset) / ROW_HEIGHT);
        return index >= 0 && index < orders.size() ? index : -1;
    }

    private List<RestaurantOrderInfo> currentOrders() {
        return this.page == PAGE_COOKING ? this.cooking : this.serving;
    }

    private void clampScroll() {
        float max = Math.max(0, this.currentOrders().size() * ROW_HEIGHT - this.listArea.height);
        this.scrollOffset = Mth.clamp(this.scrollOffset, -max, 0);
    }

    private static ItemStack getDish(RestaurantOrderInfo info) {
        ItemStack[] items = info.dish().getItems();
        return items.length > 0 ? items[0] : ItemStack.EMPTY;
    }

    static {
        CROSS_MARK = new ImageData("textures/gui/restaurant_menu/cross_mark.png", 0, 0, 12, 12, 12, 12);
        CROSS_MARK_HOVERED = new ImageData("textures/gui/restaurant_menu/cross_mark_hovered.png", 0, 0, 12, 12, 12, 12);
    }
}
