package com.mastermarisa.maid_restaurant.client.gui.screen;

import com.mastermarisa.maid_restaurant.client.event.ClientRestaurantList;
import com.mastermarisa.maid_restaurant.client.gui.widget.GuideSelectOverlay;
import com.mastermarisa.maid_restaurant.client.gui.widget.ImageData;
import com.mastermarisa.maid_restaurant.client.gui.widget.RestaurantKeySelector;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.data.menu.MenuData;
import com.mastermarisa.maid_restaurant.data.menu.MenuEntry;
import com.mastermarisa.maid_restaurant.data.menu.OrderEntry;
import com.mastermarisa.maid_restaurant.data.menu.RecipeInfo;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.item.MenuKind;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.message.BindMenuRestaurantMessage;
import com.mastermarisa.maid_restaurant.network.message.RestaurantActionMessage;
import com.mastermarisa.maid_restaurant.network.message.SubmitOrdersMessage;
import com.mastermarisa.maid_restaurant.network.message.UpdateMenuEntryMessage;
import com.mastermarisa.maid_restaurant.utils.ClientUtil;
import com.mastermarisa.maid_restaurant.utils.RenderUtil;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.awt.*;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public class MenuScreen extends ModScreen {
    private static final ImageData MENU;
    private static final ImageData CLIPBOARD;
    private static final ImageData CLIP_BOARD_EMPTY;
    private static final ImageData CROSS_MARK;
    private static final ImageData CROSS_MARK_HOVERED;
    private static final ImageData SEND_ORDER;
    private static final ImageData SEND_ORDER_HOVERED;
    private static final ImageData SEND_BELL;
    private static final ImageData SEND_BELL_HOVERED;
    private static final ImageData BOOKMARK;
    private static final ImageData BOOKMARK_HOVERED;
    private static final ImageData PENCIL;
    private static final ImageData ERASER;
    private static final ImageData ELLIPSIS;
    private static final Color COMMON;
    private static final int MAX_ORDER_COUNT;
    private static final int ENTRIES_PER_PAGE;

    private final Rectangle menuArea;
    private final Rectangle[] menuEntryBtns;
    private final Rectangle[] orderEntryBtns;
    private final Rectangle[] cancelBtns;
    private final Rectangle orderBtn;
    private final Rectangle bookmarkBtn;
    private final Rectangle unbindBtn;
    private final Rectangle guideSelectBtn;
    private final Rectangle saveBtn;
    private final Rectangle[] eraserBtns;

    private final ItemStack itemStack;
    private final MenuKind kind;
    private final ImageData sendIcon;
    private final ImageData sendIconHovered;
    private final Map<Integer, MenuEntry> menuEntries;
    private final PendingOrder[] orders;
    private final GuideSelectOverlay overlay;
    private final EditBox nameEditBox;

    private RestaurantKeySelector selector;
    private RestaurantKey restaurant;
    private int maxPage;
    private int currentPage;

    private boolean editing;
    private int selectedSlot = -1;
    @Nullable
    private MenuEntry editingEntry;

    private record PendingOrder(int slot, OrderEntry entry) {
    }

    public MenuScreen(ItemStack itemStack, MenuKind kind, Player player) {
        super(Component.empty());
        this.itemStack = itemStack;
        this.kind = kind;
        boolean bell = kind == MenuKind.BELL;
        this.sendIcon = bell ? SEND_BELL : SEND_ORDER;
        this.sendIconHovered = bell ? SEND_BELL_HOVERED : SEND_ORDER_HOVERED;
        this.menuEntries = MenuData.getEntries(itemStack);
        this.restaurant = RestaurantKey.get(itemStack);

        this.overlay = new GuideSelectOverlay(player.getInventory(), this::onSelectRecipe);
        this.nameEditBox = new EditBox(Minecraft.getInstance().font, 0, 0, 100, 14, Component.empty());
        this.nameEditBox.setMaxLength(30);
        this.nameEditBox.setBordered(false);
        this.nameEditBox.setCanLoseFocus(true);
        this.nameEditBox.setTextColor(COMMON.getRGB());
        this.selector = this.createSelector();

        this.orders = new PendingOrder[MAX_ORDER_COUNT];
        this.menuArea = new Rectangle(132, 165);
        this.menuEntryBtns = new Rectangle[ENTRIES_PER_PAGE];
        for (int i = 0; i < ENTRIES_PER_PAGE; i++) {
            this.menuEntryBtns[i] = new Rectangle(94, 16);
        }
        this.orderEntryBtns = new Rectangle[MAX_ORDER_COUNT];
        for (int i = 0; i < MAX_ORDER_COUNT; i++) {
            this.orderEntryBtns[i] = new Rectangle(108, 16);
        }
        this.cancelBtns = new Rectangle[MAX_ORDER_COUNT];
        for (int i = 0; i < MAX_ORDER_COUNT; i++) {
            this.cancelBtns[i] = new Rectangle(12, 12);
        }
        this.eraserBtns = new Rectangle[ENTRIES_PER_PAGE];
        for (int i = 0; i < ENTRIES_PER_PAGE; i++) {
            this.eraserBtns[i] = new Rectangle(12, 12);
        }
        this.orderBtn = new Rectangle(20, 18);
        this.bookmarkBtn = new Rectangle(32, 32);
        this.unbindBtn = new Rectangle(12, 12);
        this.guideSelectBtn = new Rectangle(94, 124);
        this.saveBtn = new Rectangle(12, 12);
        this.recalculatePages();
        this.layout();
    }

    private RestaurantKeySelector createSelector() {
        return new RestaurantKeySelector(new Rectangle(0, 0, 94, 14), 5, new RestaurantKeySelector.Actions() {
            @Override
            public void onSelect(UUID restaurant) {
                String name = ClientRestaurantList.nameOf(restaurant);
                MenuScreen.this.restaurant = new RestaurantKey(restaurant, name == null ? "" : name);
                MenuScreen.this.selector.setCurrent(MenuScreen.this.restaurant,
                        MenuScreen.this.minecraft == null || MenuScreen.this.minecraft.player == null
                                ? null : MenuScreen.this.minecraft.player.getUUID());
                NetworkHandler.sendToServer(new BindMenuRestaurantMessage(restaurant));
            }

            @Override
            public void onCreate(String name) {
                NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.CREATE, null, name));
            }

            @Override
            public void onRename(UUID restaurant, String name) {
                NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.RENAME, restaurant, name));
            }

            @Override
            public void onDelete(UUID restaurant) {
                NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.DELETE, restaurant, ""));
            }
        });
    }

    public static void open(ItemStack itemStack) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.isSameThread()) {
            return;
        }
        MenuKind kind = MenuKind.of(itemStack);
        if (kind == null) {
            return;
        }
        minecraft.setScreen(new MenuScreen(itemStack, kind, minecraft.player));
    }

    @Override
    protected void init() {
        super.init();
        this.layout();
        if (this.editing && this.editingEntry != null && this.editingEntry.getRoot() != null) {
            this.removeWidget(this.nameEditBox);
            this.addRenderableWidget(this.nameEditBox);
        }
        if (!this.editing && RestaurantKey.get(this.currentStack()).isEmpty()) {
            this.toggleEditing();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // 1.21.1: Screen#render already calls renderBackground(graphics, mouseX, mouseY, partialTick).
        super.render(graphics, mouseX, mouseY, partialTick);

        MENU.renderCentered(graphics, getScreenCenterX() + 107, getScreenCenterY() + 7);
        if (this.editing) {
            this.renderEditMode(graphics, mouseX, mouseY, partialTick);
        } else {
            this.renderOrderMode(graphics, mouseX, mouseY);
        }
        this.renderBookmark(graphics, mouseX, mouseY);

        if (this.overlay.active) {
            this.overlay.render(graphics, mouseX, mouseY);
        }
    }

    private void renderOrderMode(GuiGraphics graphics, int mouseX, int mouseY) {
        int centerX = getScreenCenterX();
        int centerY = getScreenCenterY();
        for (int i = 0; i < ENTRIES_PER_PAGE; i++) {
            int x = centerX + 40;
            int y = centerY - 53 + i * 32;
            graphics.fill(x, y + 15, x + 94, y + 16, COMMON.getRGB());
            MenuEntry entry = this.menuEntries.get(currentPage * ENTRIES_PER_PAGE + i);
            if (entry != null && entry.getRoot() != null) {
                Component text = Component.literal(entry.getName() == null ? "" : entry.getName()).withStyle(ChatFormatting.BOLD);
                graphics.renderItem(entry.getInfo().output(), x + 1, y - 1);
                RenderUtil.drawString(graphics, this.font, text, x + 19, y + 4, 1F, COMMON.getRGB());
            }
        }
        this.renderPageIndicator(graphics);

        CLIPBOARD.renderCentered(graphics, centerX - 100, centerY - 5);
        int x = centerX - 164;
        int y = centerY - 65;
        for (int i = 0; i < this.orders.length; i++) {
            PendingOrder pending = this.orders[i];
            if (pending == null) {
                break;
            }
            MenuEntry entry = pending.entry().getEntry();
            RecipeInfo info = entry.getInfo();
            graphics.renderItem(info.output(), x, y + 18 * i);
            Component text = Component.literal(entry.getName() == null ? "" : entry.getName()).withStyle(ChatFormatting.BOLD);
            graphics.drawString(this.font, text, x + 17, y + 5 + 18 * i, COMMON.getRGB(), false);
            graphics.drawString(this.font, "x%d".formatted(pending.entry().getCount()), x + 100, y + 5 + 18 * i, COMMON.getRGB(), false);
            if (this.cancelBtns[i].contains(mouseX, mouseY)) {
                CROSS_MARK_HOVERED.render(graphics, this.cancelBtns[i].x, this.cancelBtns[i].y);
            } else {
                CROSS_MARK.render(graphics, this.cancelBtns[i].x, this.cancelBtns[i].y);
            }
        }

        if (this.orders[0] != null) {
            if (this.orderBtn.contains(mouseX, mouseY)) {
                this.sendIconHovered.render(graphics, this.orderBtn.x, this.orderBtn.y);
            } else {
                this.sendIcon.render(graphics, this.orderBtn.x, this.orderBtn.y);
            }
        }
    }

    private void renderEditMode(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int centerX = getScreenCenterX();
        int centerY = getScreenCenterY();
        Font font = this.font;

        this.selector.setCurrent(this.restaurant.isEmpty() ? null : this.restaurant, RestaurantKey.getOwner(this.currentStack()));
        this.selector.render(graphics, mouseX, mouseY);

        if (!this.restaurant.isEmpty()) {
            if (this.unbindBtn.contains(mouseX, mouseY)) {
                CROSS_MARK_HOVERED.render(graphics, this.unbindBtn.x, this.unbindBtn.y);
                graphics.renderTooltip(font, Component.translatable("gui.maid_restaurant.unbind"), mouseX, mouseY);
            } else {
                CROSS_MARK.render(graphics, this.unbindBtn.x, this.unbindBtn.y);
            }
        }

        for (int i = 0; i < ENTRIES_PER_PAGE; i++) {
            int x = centerX + 40;
            int y = centerY - 53 + i * 32;
            int slot = currentPage * ENTRIES_PER_PAGE + i;
            graphics.fill(x, y + 15, x + 94, y + 16, COMMON.getRGB());

            if (this.selectedSlot == slot) {
                RenderUtil.drawString(graphics, font, Component.literal("<").withStyle(ChatFormatting.BOLD),
                        x + 97, y + 6, 0.8F, COMMON.getRGB());
            }

            MenuEntry entry = this.menuEntries.get(slot);
            if (entry == null || entry.getRoot() == null) {
                continue;
            }
            Component text = Component.literal(entry.getName() == null ? "" : entry.getName()).withStyle(ChatFormatting.BOLD);
            graphics.renderItem(entry.getInfo().output(), x + 1, y - 1);
            RenderUtil.drawString(graphics, font, text, x + 19, y + 4, 1F, COMMON.getRGB());
            ERASER.render(graphics, this.eraserBtns[i].x, this.eraserBtns[i].y);
        }

        this.renderPageIndicator(graphics);
        this.renderEditorClipboard(graphics, mouseX, mouseY, partialTick);
    }

    private void renderEditorClipboard(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int centerX = getScreenCenterX();
        int centerY = getScreenCenterY();
        Font font = this.font;

        if (this.editingEntry == null) {
            CLIPBOARD.renderCentered(graphics, centerX - 100, centerY - 5);
            Component text = Component.translatable("gui.maid_restaurant.select_entry").withStyle(ChatFormatting.BOLD);
            graphics.drawString(font, text, centerX - 100 - font.width(text) / 2, centerY, COMMON.getRGB(), false);
            return;
        }

        if (this.editingEntry.getRoot() == null) {
            CLIP_BOARD_EMPTY.renderCentered(graphics, centerX - 100, centerY - 5);
            RenderUtil.drawString(graphics, font, Component.literal("+"), centerX - 105, centerY - 2, 2.0F, COMMON.getRGB());
            return;
        }

        CLIPBOARD.renderCentered(graphics, centerX - 100, centerY - 5);
        int x = centerX - 164;
        int y = centerY - 67;
        Component dish = Component.translatable("gui.maid_restaurant.dish").withStyle(ChatFormatting.BOLD);
        Component method = Component.translatable("gui.maid_restaurant.cooking_method").withStyle(ChatFormatting.BOLD);
        Component ingredients = Component.translatable("gui.maid_restaurant.ingredients").withStyle(ChatFormatting.BOLD);
        RecipeInfo info = this.editingEntry.getInfo();

        graphics.drawString(font, dish, x, y, COMMON.getRGB(), false);
        y += 12;
        graphics.renderItem(info.output(), x, y);
        y += 20;
        graphics.drawString(font, method, x, y, COMMON.getRGB(), false);
        y += 12;
        if (info.workBlocks().size() > 6) {
            for (int i = 0; i < 5; i++) {
                graphics.renderItem(info.workBlocks().get(i), x + 20 * i, y);
            }
            ELLIPSIS.render(graphics, x + 90, y);
        } else {
            for (int i = 0; i < Math.min(6, info.workBlocks().size()); i++) {
                graphics.renderItem(info.workBlocks().get(i), x + 20 * i, y);
            }
        }
        y += 20;

        long gameTime = ClientUtil.gameTime();
        graphics.drawString(font, ingredients, x, y, COMMON.getRGB(), false);
        y += 12;
        for (int i = 0; i < Math.min(6, info.inputs().size()); i++) {
            RenderUtil.renderIngredient(graphics, info.inputs().get(i), x + 20 * i, y, gameTime, 20);
        }
        y += 20;
        if (info.inputs().size() > 6) {
            if (info.inputs().size() > 12) {
                for (int i = 6; i < 11; i++) {
                    RenderUtil.renderIngredient(graphics, info.inputs().get(i), x + 20 * (i - 6), y, gameTime, 20);
                }
                ELLIPSIS.render(graphics, x + 90, y);
            } else {
                for (int i = 6; i < Math.min(12, info.inputs().size()); i++) {
                    RenderUtil.renderIngredient(graphics, info.inputs().get(i), x + 20 * (i - 6), y, gameTime, 20);
                }
            }
        }

        graphics.fill(this.nameEditBox.getX() - 2, this.nameEditBox.getY() + 9,
                this.nameEditBox.getX() + 105, this.nameEditBox.getY() + 10, COMMON.getRGB());
        this.nameEditBox.render(graphics, mouseX, mouseY, partialTick);
        PENCIL.render(graphics, this.saveBtn.x, this.saveBtn.y);
    }

    private void renderPageIndicator(GuiGraphics graphics) {
        String text = this.editing
                ? String.valueOf(this.currentPage + 1)
                : "%d/%d".formatted(this.currentPage + 1, this.maxPage);
        RenderUtil.drawCenteredString(graphics, this.font, text,
                getScreenCenterX() + 90, getScreenCenterY() + 79, 0, 0.6F, COMMON.getRGB(), false);
    }

    private void renderBookmark(GuiGraphics graphics, int mouseX, int mouseY) {
        boolean hovered = this.bookmarkBtn.contains(mouseX, mouseY);
        ImageData icon = hovered || this.editing ? BOOKMARK_HOVERED : BOOKMARK;
        icon.render(graphics, this.bookmarkBtn.x, this.bookmarkBtn.y);
        if (hovered) {
            Component tooltip;
            if (this.editing) {
                tooltip = Component.translatable(this.restaurant.isEmpty()
                        ? "message.maid_restaurant.bind_restaurant_first"
                        : "gui.maid_restaurant.bookmark.exit");
            } else {
                tooltip = Component.translatable("gui.maid_restaurant.bookmark.edit");
            }
            graphics.renderTooltip(this.font, tooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        if (this.overlay.active) {
            if (this.overlay.frame.contains(mouseX, mouseY)) {
                return this.overlay.onMouseClicked(mouseX, mouseY, button);
            }
            this.overlay.active = false;
            return true;
        }

        if (this.bookmarkBtn.contains(mouseX, mouseY)) {
            this.toggleEditing();
            return true;
        }

        if (this.editing) {
            return this.handleEditingClick(mouseX, mouseY, button);
        }
        return this.handleOrderClick(mouseX, mouseY, button);
    }

    private boolean handleOrderClick(double mouseX, double mouseY, int button) {
        if (this.orders[0] != null && this.orderBtn.contains(mouseX, mouseY)) {
            List<SubmitOrdersMessage.Order> orderList = Arrays.stream(this.orders)
                    .filter(Objects::nonNull)
                    .map(pending -> new SubmitOrdersMessage.Order(pending.slot(), pending.entry().getCount()))
                    .toList();
            NetworkHandler.sendToServer(new SubmitOrdersMessage(this.kind, this.restaurant, orderList));
            if (this.minecraft != null) {
                this.minecraft.setScreen(null);
            }
            return true;
        }

        for (int i = 0; i < this.menuEntryBtns.length; i++) {
            int slot = currentPage * ENTRIES_PER_PAGE + i;
            MenuEntry entry = this.menuEntries.get(slot);
            if (this.menuEntryBtns[i].contains(mouseX, mouseY) && entry != null && entry.getRoot() != null
                    && this.orders[this.orders.length - 1] == null) {
                this.addOrder(slot, entry);
                return true;
            }
        }

        for (int i = 0; i < this.cancelBtns.length; i++) {
            if (this.orders[i] != null && this.cancelBtns[i].contains(mouseX, mouseY)) {
                this.removeOrder(i);
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleEditingClick(double mouseX, double mouseY, int button) {
        if (this.selector.onMouseClicked(mouseX, mouseY, button)) {
            return true;
        }

        if (!this.restaurant.isEmpty() && this.unbindBtn.contains(mouseX, mouseY)) {
            this.restaurant = RestaurantKey.EMPTY;
            this.selector.setCurrent(null, null);
            NetworkHandler.sendToServer(new BindMenuRestaurantMessage(RestaurantKey.NONE));
            return true;
        }

        for (int i = 0; i < ENTRIES_PER_PAGE; i++) {
            int slot = currentPage * ENTRIES_PER_PAGE + i;
            MenuEntry entry = this.menuEntries.get(slot);
            if (entry != null && entry.getRoot() != null) {
                if (this.eraserBtns[i].contains(mouseX, mouseY)) {
                    this.removeEntry(slot);
                    return true;
                }
                if (this.menuEntryBtns[i].contains(mouseX, mouseY)) {
                    this.selectEntry(slot, entry);
                    return true;
                }
            } else if (this.menuEntryBtns[i].contains(mouseX, mouseY)) {
                this.startAdding(slot);
                return true;
            }
        }

        if (this.editingEntry != null && this.editingEntry.getRoot() == null
                && this.guideSelectBtn.contains(mouseX, mouseY)) {
            this.overlay.active = true;
            return true;
        }

        if (this.editingEntry != null && this.editingEntry.getRoot() != null
                && this.saveBtn.contains(mouseX, mouseY)) {
            this.saveEntry();
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.editing) {
            if (this.selector.onMouseScrolled(mouseX, mouseY, 0, scrollY)) {
                return true;
            }
            if (this.menuArea.contains(mouseX, mouseY)) {
                this.currentPage = Mth.clamp(this.currentPage - Mth.sign(scrollY), 0, maxEditPage());
                return true;
            }
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }

        if (this.menuArea.contains(mouseX, mouseY)) {
            this.currentPage = Mth.clamp(this.currentPage - Mth.sign(scrollY), 0, this.maxPage - 1);
            return true;
        }

        for (int i = 0; i < this.orderEntryBtns.length; i++) {
            PendingOrder pending = this.orders[i];
            if (this.orderEntryBtns[i].contains(mouseX, mouseY) && pending != null) {
                OrderEntry order = pending.entry();
                order.setCount(Mth.clamp(order.getCount() + (int) scrollY, 1, 64));
                return true;
            }
        }

        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void tick() {
        super.tick();
        this.selector.tick();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.editing) {
            if (this.selector.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            if (this.nameEditBox.isFocused()) {
                if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
                    this.saveEntry();
                    return true;
                }
                if (keyCode == InputConstants.KEY_ESCAPE) {
                    this.nameEditBox.setFocused(false);
                    this.setFocused(null);
                    return true;
                }
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.editing && this.selector.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        String text = this.nameEditBox.getValue();
        boolean focused = this.nameEditBox.isFocused();
        super.resize(minecraft, width, height);
        this.nameEditBox.setValue(text);
        this.nameEditBox.setFocused(focused);
        this.layout();
        this.overlay.resize();
        if (this.editing && this.editingEntry != null && this.editingEntry.getRoot() != null) {
            this.removeWidget(this.nameEditBox);
            this.addRenderableWidget(this.nameEditBox);
            if (focused) {
                this.setFocused(this.nameEditBox);
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void showBindHint() {
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.displayClientMessage(
                    Component.translatable("message.maid_restaurant.bind_restaurant_first")
                            .withStyle(ChatFormatting.RED), true);
        }
    }

    private void layout() {
        int centerX = getScreenCenterX();
        int centerY = getScreenCenterY();
        this.menuArea.setLocation(centerX + 27, centerY - 81);
        for (int i = 0; i < ENTRIES_PER_PAGE; i++) {
            this.menuEntryBtns[i].setLocation(centerX + 40, centerY - 53 + i * 32);
            this.eraserBtns[i].setLocation(centerX + 26, centerY - 51 + i * 32);
        }
        for (int i = 0; i < this.orderEntryBtns.length; i++) {
            this.orderEntryBtns[i].setLocation(centerX - 164, centerY - 65 + i * 18);
        }
        for (int i = 0; i < this.cancelBtns.length; i++) {
            this.cancelBtns[i].setLocation(centerX - 44, centerY - 63 + i * 18);
        }
        this.orderBtn.setLocation(centerX - 164, centerY + 70);
        this.bookmarkBtn.setLocation(centerX + 148, centerY - 61);
        this.unbindBtn.setLocation(centerX + 136, centerY - 75);
        this.guideSelectBtn.setLocation(centerX - 147, centerY - 58);
        this.selector.setMinX(centerX + 40);
        this.selector.setMinY(centerY - 75);

        this.nameEditBox.setX(centerX - 165);
        this.nameEditBox.setY(centerY + 78);
        this.saveBtn.setLocation(this.nameEditBox.getX() + 111, this.nameEditBox.getY() - 2);
    }

    private void toggleEditing() {
        if (this.editing) {
            if (this.restaurant.isEmpty()) {
                this.showBindHint();
                return;
            }
            this.setEditing(false);
            return;
        }
        if (!this.canEditLocally()) {
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.displayClientMessage(
                        RestaurantRegistry.failMessage(RestaurantRegistry.Fail.NOT_OWNER), true);
            }
            return;
        }
        this.refreshFromStack();
        this.setEditing(true);
        this.selectedSlot = -1;
        this.editingEntry = null;
        this.nameEditBox.setValue("");
        this.removeWidget(this.nameEditBox);
        this.recalculatePages();
        NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.LIST, null, ""));
    }

    private void setEditing(boolean editing) {
        this.editing = editing;
        if (!editing) {
            this.overlay.active = false;
            this.nameEditBox.setFocused(false);
            this.removeWidget(this.nameEditBox);
            this.setFocused(null);
            this.selectedSlot = -1;
            this.editingEntry = null;
            this.recalculatePages();
        }
    }

    private void refreshFromStack() {
        ItemStack stack = this.currentStack();
        this.menuEntries.clear();
        this.menuEntries.putAll(MenuData.getEntries(stack));
        this.restaurant = RestaurantKey.get(stack);
        this.recalculatePages();
        this.selector.setCurrent(this.restaurant.isEmpty() ? null : this.restaurant, RestaurantKey.getOwner(stack));
    }

    private ItemStack currentStack() {
        if (this.minecraft != null && this.minecraft.player != null) {
            ItemStack main = this.minecraft.player.getMainHandItem();
            if (MenuKind.of(main) != null) {
                return main;
            }
        }
        return this.itemStack;
    }

    private boolean canEditLocally() {
        ItemStack stack = this.currentStack();
        RestaurantKey key = RestaurantKey.get(stack);
        if (key.isEmpty() || !ClientRestaurantList.received()) {
            return true;
        }
        if (ClientRestaurantList.nameOf(key.uuid()) != null) {
            return true;
        }
        UUID owner = RestaurantKey.getOwner(stack);
        return owner == null || ClientUtil.isLocalPlayer(owner);
    }

    private void selectEntry(int slot, MenuEntry entry) {
        this.selectedSlot = slot;
        this.editingEntry = entry.copy();
        this.nameEditBox.setValue(entry.getName() == null ? "" : entry.getName());
        this.removeWidget(this.nameEditBox);
        this.addRenderableWidget(this.nameEditBox);
        this.nameEditBox.setFocused(true);
        this.setFocused(this.nameEditBox);
    }

    private void startAdding(int slot) {
        this.selectedSlot = slot;
        this.editingEntry = new MenuEntry();
        this.nameEditBox.setValue("");
        this.removeWidget(this.nameEditBox);
        this.setFocused(null);
    }

    private void onSelectRecipe(RecipeNode root) {
        if (this.editingEntry == null) {
            this.editingEntry = new MenuEntry();
        }
        this.editingEntry.setRoot(root);
        if (this.nameEditBox.getValue().isBlank()) {
            this.nameEditBox.setValue(this.defaultEntryName(root));
        }
        this.removeWidget(this.nameEditBox);
        this.addRenderableWidget(this.nameEditBox);
        this.nameEditBox.setFocused(true);
        this.setFocused(this.nameEditBox);
    }

    private void saveEntry() {
        if (this.selectedSlot < 0 || this.editingEntry == null || this.editingEntry.getRoot() == null) {
            return;
        }
        String name = this.nameEditBox.getValue().trim();
        if (name.isEmpty()) {
            name = this.defaultEntryName(this.editingEntry.getRoot());
        }
        if (name.length() > UpdateMenuEntryMessage.MAX_NAME_LENGTH) {
            name = name.substring(0, UpdateMenuEntryMessage.MAX_NAME_LENGTH);
        }
        this.nameEditBox.setValue(name);
        this.editingEntry.setName(name);
        MenuEntry saved = this.editingEntry.copy();
        this.menuEntries.put(this.selectedSlot, saved);
        this.recalculatePages();
        this.nameEditBox.setFocused(false);
        this.setFocused(null);
        NetworkHandler.sendToServer(new UpdateMenuEntryMessage.Update(this.selectedSlot, saved.serializeNBT()));
    }

    private void removeEntry(int slot) {
        this.menuEntries.remove(slot);
        if (this.selectedSlot == slot) {
            this.selectedSlot = -1;
            this.editingEntry = null;
            this.removeWidget(this.nameEditBox);
            this.setFocused(null);
        }
        this.recalculatePages();
        NetworkHandler.sendToServer(new UpdateMenuEntryMessage.Remove(slot));
    }

    private String defaultEntryName(RecipeNode root) {
        Ingredient ingredient = root.getIngredient();
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? "" : items[0].getHoverName().getString();
    }

    private void recalculatePages() {
        int maxIndex = this.menuEntries.keySet().stream().mapToInt(Integer::intValue).max().orElse(-1);
        int used = maxIndex < 0 ? 0 : maxIndex + 1;
        this.maxPage = Math.max(1, Mth.positiveCeilDiv(used, ENTRIES_PER_PAGE));
        int page = this.editing ? maxEditPage() : this.maxPage - 1;
        this.currentPage = Mth.clamp(this.currentPage, 0, page);
    }

    private int maxEditPage() {
        return (UpdateMenuEntryMessage.MAX_INDEX + 1) / ENTRIES_PER_PAGE - 1;
    }

    private void addOrder(int slot, MenuEntry entry) {
        for (int i = 0; i < MAX_ORDER_COUNT; i++) {
            if (this.orders[i] == null) {
                this.orders[i] = new PendingOrder(slot, new OrderEntry(1, entry));
                break;
            }
        }
    }

    private void removeOrder(int index) {
        for (int i = index + 1; i < MAX_ORDER_COUNT; i++) {
            this.orders[i - 1] = this.orders[i];
        }
        this.orders[MAX_ORDER_COUNT - 1] = null;
    }

    public static int getScreenCenterX() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2;
    }

    public static int getScreenCenterY() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight() / 2;
    }

    static {
        MENU = new ImageData("textures/gui/restaurant_menu.png", 25, 11, 182, 185, 360, 358);
        CLIPBOARD = new ImageData("textures/gui/clipboard.png", 76, 13, 167, 224, 359, 278);
        CLIP_BOARD_EMPTY = new ImageData("textures/gui/clipboard2.png", 76, 13, 167, 224, 359, 278);
        CROSS_MARK = new ImageData("textures/gui/restaurant_menu/cross_mark.png", 0, 0, 12, 12, 12, 12);
        CROSS_MARK_HOVERED = new ImageData("textures/gui/restaurant_menu/cross_mark_hovered.png", 0, 0, 12, 12, 12, 12);
        SEND_ORDER = new ImageData("textures/gui/restaurant_menu/send_order.png", 0, 0, 20, 18, 20, 18);
        SEND_ORDER_HOVERED = new ImageData("textures/gui/restaurant_menu/send_order_hovered.png", 0, 0, 20, 18, 20, 18);
        SEND_BELL = new ImageData("textures/gui/restaurant_menu/bell.png", 0, 0, 20, 18, 20, 18);
        SEND_BELL_HOVERED = new ImageData("textures/gui/restaurant_menu/bell_hovered.png", 0, 0, 20, 18, 20, 18);
        BOOKMARK = new ImageData("textures/gui/restaurant_menu/bookmark.png", 0, 0, 32, 32, 32, 32);
        BOOKMARK_HOVERED = new ImageData("textures/gui/restaurant_menu/bookmark_hovered.png", 0, 0, 32, 32, 32, 32);
        PENCIL = new ImageData("textures/gui/pencil.png", 0, 0, 12, 12, 12, 12);
        ERASER = new ImageData("textures/gui/eraser.png", 0, 0, 12, 12, 12, 12);
        ELLIPSIS = new ImageData("textures/gui/ellipsis.png", 0, 0, 16, 16, 16, 16);
        COMMON = new Color(178, 148, 135);
        MAX_ORDER_COUNT = 7;
        ENTRIES_PER_PAGE = 4;
    }
}
