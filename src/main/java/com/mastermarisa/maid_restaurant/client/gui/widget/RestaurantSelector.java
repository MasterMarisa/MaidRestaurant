package com.mastermarisa.maid_restaurant.client.gui.widget;

import com.mastermarisa.maid_restaurant.client.event.ClientRestaurantList;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.network.NetworkHandler;
import com.mastermarisa.maid_restaurant.network.message.BindRestaurantMessage;
import com.mastermarisa.maid_restaurant.network.message.RestaurantActionMessage;
import com.mastermarisa.maid_restaurant.network.message.RestaurantListMessage;
import com.mastermarisa.maid_restaurant.utils.ClientUtil;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.awt.*;
import java.util.List;
import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public class RestaurantSelector extends UIElement {
    private static final ImageData BACKGROUND_IDLE = ImageData.gui("chef_license/dropdown_idle.png", 0, 0, 107, 18, 107, 18);
    private static final ImageData BACKGROUND_DROP = ImageData.gui("chef_license/dropdown_background.png", 0, 0, 108, 91, 108, 91);
    private static final ImageData ARROW_DOWN = ImageData.gui("chef_license/down.png", 0, 0, 16, 16, 16,16);
    private static final ImageData ARROW_DOWN_HOVERED = ImageData.gui("chef_license/down_hovered.png", 0, 0, 16, 16, 16,16);
    private static final ImageData ARROW_UP = ImageData.gui("chef_license/up.png", 0, 0, 16, 16, 16,16);
    private static final ImageData ARROW_UP_HOVERED = ImageData.gui("chef_license/up_hovered.png", 0, 0, 16, 16, 16,16);
    private static final ImageData SLIDER = ImageData.gui("chef_license/dropdown_slider.png", 0, 0, 8, 46, 8, 46);
    private static final ImageData SLIDING_BLOCK = ImageData.gui("chef_license/dropdown_slider_sliding_block.png", 0, 0, 4, 10, 4, 10);
    private static final ImageData SLIDING_BLOCK_HOVERED = ImageData.gui("chef_license/dropdown_slider_sliding_block_hovered.png", 0, 0, 4, 10, 4, 10);
    private static final ImageData SLIDING_BLOCK_CLICK = ImageData.gui("chef_license/dropdown_slider_sliding_block_click.png", 0, 0, 4, 10, 4, 10);
    private static final ImageData ADD_NEW = ImageData.gui("chef_license/dropdown_addnew.png", 0, 0, 90, 15, 90, 15);
    private static final ImageData ADD_NEW_HOVERED = ImageData.gui("chef_license/dropdown_addnew_hovered.png", 0, 0, 90, 15, 90, 15);
    private static final ImageData LINE_SELECTED = ImageData.gui("chef_license/dropdown_selected.png", 0, 0, 90, 16, 90, 16);
    private static final ImageData LINE_HOVERED = ImageData.gui("chef_license/dropdown_hovered.png", 0, 0, 90, 16, 90, 16);
    private static final ImageData RENAME = ImageData.gui("chef_license/rename.png", 0, 0, 16, 16, 16, 16);
    private static final ImageData RENAME_HOVERED = ImageData.gui("chef_license/rename_hovered.png", 0, 0, 16, 16, 16, 16);
    private static final ImageData YES = ImageData.gui("chef_license/yes.png", 0, 0, 16, 16, 16, 16);
    private static final ImageData YES_HOVERED = ImageData.gui("chef_license/yes_hovered.png", 0, 0, 16, 16, 16, 16);
    private static final ImageData NO = ImageData.gui("chef_license/no.png", 0, 0, 16, 16, 16, 16);
    private static final ImageData NO_HOVERED = ImageData.gui("chef_license/no_hovered.png", 0, 0, 16, 16, 16, 16);

    private static final int TEXT_COLOR = 0xFFCBD7FF;
    private static final int MAX_NAME_LENGTH = 30;
    private static final int ROW_HEIGHT = 15;
    private static final int ROW_GAP = 3;
    private static final int PADDING = 2;
    private static final int SCROLL_ROWS = 3;
    private static final int ROW_WIDTH = 90;
    private static final int ADD_NEW_Y = 74;
    private static final int SLIDER_HEIGHT_REDUCTION = 6;
    private static final int BUTTON_SIZE = 12;
    private static final int BUTTON_OFFSET_X = -4;
    private static final int BUTTON_OFFSET_Y = -1;

    private final EditBox editBox;
    private final IconButton addNewButton;
    private final IconButton upButton;
    private final IconButton downButton;
    private int knownVersion;
    private boolean expanded;
    private boolean editing;
    @Nullable
    private UUID editingId;
    private int scroll;
    private boolean draggingSlider;
    @Nullable
    private RestaurantKey current;
    @Nullable
    private UUID currentOwner;
    @Nullable
    private Component hoverTooltip;

    public RestaurantSelector(Rectangle frame) {
        super(frame);
        this.editBox = new EditBox(Minecraft.getInstance().font,
                frame.x + PADDING, frame.y + 1, frame.width - PADDING * 2, 14, Component.empty());
        this.editBox.setMaxLength(MAX_NAME_LENGTH);
        this.editBox.setBordered(false);
        this.editBox.setTextColor(TEXT_COLOR);
        this.editBox.setCanLoseFocus(false);
        this.addNewButton = new IconButton(this.addNewRect(),
                ADD_NEW, ADD_NEW_HOVERED,
                Component.translatable("gui.maid_restaurant.restaurant.create"),
                this::addNew);
        this.upButton = new IconButton(new Rectangle(16, 16),
                ARROW_UP, ARROW_UP_HOVERED,
                Component.empty(),
                () -> this.scroll = Mth.clamp(this.scroll - 1, 0, this.maxScroll()));
        this.downButton = new IconButton(new Rectangle(16, 16),
                ARROW_DOWN, ARROW_DOWN_HOVERED,
                Component.empty(),
                () -> this.scroll = Mth.clamp(this.scroll + 1, 0, this.maxScroll()));
        this.knownVersion = ClientRestaurantList.version();
    }

    public void setCurrent(@Nullable RestaurantKey restaurant, @Nullable UUID owner) {
        this.current = restaurant;
        this.currentOwner = owner;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY) {
        this.refresh();
        this.hoverTooltip = null;
        Font font = Minecraft.getInstance().font;
        if (!this.expanded) {
            BACKGROUND_IDLE.render(graphics, this.frame.x, this.frame.y);
            this.drawClippedText(graphics, font, this.displayName(),
                    this.frame.x + 4, this.frame.y + 5, this.frame.width - 18);
            if (this.frame.contains(mouseX, mouseY)) {
                ARROW_DOWN_HOVERED.render(graphics, frame.x + 90, frame.y + 1);
            }
            return;
        }
        Rectangle panel = this.panel();
        Rectangle slider = this.sliderTrack();
        BACKGROUND_DROP.render(graphics, panel.x, panel.y);
        SLIDER.render(graphics, slider.x, slider.y);
        upButton.frame.setLocation(frame.x + 90, frame.y + 19);
        downButton.frame.setLocation(frame.x + 90, frame.y + 73);
        upButton.render(graphics, mouseX, mouseY);
        downButton.render(graphics, mouseX, mouseY);
        if (this.frame.contains(mouseX, mouseY)) {
            ARROW_UP_HOVERED.render(graphics, frame.x + 90, frame.y);
        }
        this.renderSliderHandle(graphics, slider, mouseX, mouseY);
        this.renderSelected(graphics, font);
        this.renderEntries(graphics, font, mouseX, mouseY);
        this.renderAddRow(graphics, mouseX, mouseY);
        if (this.hoverTooltip != null) {
            graphics.renderTooltip(font, this.hoverTooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean onMouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        if (!this.expanded) {
            if (this.frame.contains(mouseX, mouseY)) {
                this.setExpanded(true);
                return true;
            }
            return false;
        }
        if (!this.panel().contains(mouseX, mouseY)) {
            this.setExpanded(false);
            return true;
        }
        if (this.editing) {
            Rectangle editRow = this.editRowRect();
            if (editRow != null) {
                if (leftButtonRect(editRow).contains(mouseX, mouseY)) {
                    this.commit();
                    return true;
                }
                if (rightButtonRect(editRow).contains(mouseX, mouseY)) {
                    this.cancelEditing();
                    return true;
                }
            }
            return true;
        }
        if (this.frame.contains(mouseX, mouseY)) {
            this.setExpanded(false);
            return true;
        }
        List<RestaurantListMessage.Entry> entries = this.listEntries();
        for (int row = 1; row <= SCROLL_ROWS; row++) {
            if (!this.rowRect(row).contains(mouseX, mouseY)) {
                continue;
            }
            int index = this.scroll + row - 1;
            if (index >= entries.size()) {
                return true;
            }
            RestaurantListMessage.Entry entry = entries.get(index);
            Rectangle rect = this.rowRect(row);
            if (rightButtonRect(rect).contains(mouseX, mouseY)) {
                this.delete(entry);
            } else if (leftButtonRect(rect).contains(mouseX, mouseY)) {
                this.startRename(entry);
            } else {
                this.select(entry);
            }
            return true;
        }
        if (this.upButton.onMouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (this.downButton.onMouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (this.sliderTrack().contains(mouseX, mouseY)) {
            this.draggingSlider = true;
            this.dragSliderTo(mouseY);
            return true;
        }
        this.addNewButton.onMouseClicked(mouseX, mouseY, button);
        return true;
    }

    @Override
    public boolean onMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!this.expanded || !this.panel().contains(mouseX, mouseY)) {
            return false;
        }
        this.scroll = Mth.clamp(this.scroll + (scrollY > 0 ? -1 : 1), 0, this.maxScroll());
        return true;
    }

    public boolean onMouseDragged(double mouseX, double mouseY, int button) {
        if (!this.draggingSlider || button != 0) {
            return false;
        }
        this.dragSliderTo(mouseY);
        return true;
    }

    public boolean onMouseReleased(double mouseX, double mouseY, int button) {
        if (!this.draggingSlider || button != 0) {
            return false;
        }
        this.draggingSlider = false;
        return true;
    }

    public void tick() {
        // 1.21.1 no longer needs an explicit EditBox#tick call: the cursor blink is derived from Util#getMillis.
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.editing) {
            if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
                this.commit();
            } else if (keyCode == InputConstants.KEY_ESCAPE) {
                this.cancelEditing();
            } else {
                this.editBox.keyPressed(keyCode, scanCode, modifiers);
            }
            return true;
        }
        if (this.expanded && keyCode == InputConstants.KEY_ESCAPE) {
            this.setExpanded(false);
            return true;
        }
        return false;
    }

    public boolean charTyped(char codePoint, int modifiers) {
        if (!this.editing) {
            return false;
        }
        return this.editBox.charTyped(codePoint, modifiers);
    }

    public boolean isMouseOver(double mouseX, double mouseY) {
        return this.frame.contains(mouseX, mouseY) || (this.expanded && this.panel().contains(mouseX, mouseY));
    }

    private void renderSelected(GuiGraphics graphics, Font font) {
        Rectangle row = this.rowRect(0);
        this.drawClippedText(graphics, font, this.displayName(), row.x + 3, row.y + 4, row.width - 8);
    }

    private void renderEntries(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        List<RestaurantListMessage.Entry> entries = this.listEntries();
        for (int row = 1; row <= SCROLL_ROWS; row++) {
            int index = this.scroll + row - 1;
            if (index >= entries.size()) {
                break;
            }
            RestaurantListMessage.Entry entry = entries.get(index);
            Rectangle rect = this.rowRect(row);
            if (this.editing && entry.uuid().equals(this.editingId)) {
                LINE_HOVERED.render(graphics, rect.x, rect.y);
                this.renderEditRow(graphics, rect, mouseX, mouseY);
                continue;
            }
            if (this.isCurrent(entry)) {
                LINE_SELECTED.render(graphics, rect.x, rect.y);
            } else if (rect.contains(mouseX, mouseY)) {
                LINE_HOVERED.render(graphics, rect.x, rect.y);
            }
            this.drawClippedText(graphics, font, Component.literal(entry.name()),
                    rect.x + 3, rect.y + 4, rect.width - 38);
            Rectangle rename = leftButtonRect(rect);
            Rectangle delete = rightButtonRect(rect);
            (rename.contains(mouseX, mouseY) ? RENAME_HOVERED : RENAME).render(graphics, rename.x, rename.y);
            (delete.contains(mouseX, mouseY) ? NO_HOVERED : NO).render(graphics, delete.x, delete.y);
            if (rename.contains(mouseX, mouseY)) {
                this.hoverTooltip = Component.translatable("gui.maid_restaurant.restaurant.rename");
            } else if (delete.contains(mouseX, mouseY)) {
                this.hoverTooltip = Component.translatable("gui.maid_restaurant.restaurant.delete");
            }
        }
    }

    private void renderAddRow(GuiGraphics graphics, int mouseX, int mouseY) {
        Rectangle row = this.addNewRect();
        if (this.editing && this.editingId == null) {
            LINE_HOVERED.render(graphics, row.x, row.y);
            this.renderEditRow(graphics, row, mouseX, mouseY);
            return;
        }
        if (row.contains(mouseX, mouseY)) {
            this.hoverTooltip = Component.translatable("gui.maid_restaurant.restaurant.create");
        }
        this.addNewButton.render(graphics, mouseX, mouseY);
    }

    private void renderEditRow(GuiGraphics graphics, Rectangle row, int mouseX, int mouseY) {
        this.editBox.setX(row.x + 3);
        this.editBox.setY(row.y + 4);
        this.editBox.setWidth(row.width - 38);
        this.editBox.render(graphics, mouseX, mouseY, 0.0F);
        Rectangle yes = leftButtonRect(row);
        Rectangle no = rightButtonRect(row);
        (yes.contains(mouseX, mouseY) ? YES_HOVERED : YES).render(graphics, yes.x, yes.y);
        (no.contains(mouseX, mouseY) ? NO_HOVERED : NO).render(graphics, no.x, no.y);
        if (yes.contains(mouseX, mouseY)) {
            this.hoverTooltip = Component.translatable("gui.maid_restaurant.restaurant.confirm");
        } else if (no.contains(mouseX, mouseY)) {
            this.hoverTooltip = Component.translatable("gui.maid_restaurant.restaurant.cancel");
        }
    }

    private void renderSliderHandle(GuiGraphics graphics, Rectangle slider, int mouseX, int mouseY) {
        int travel = slider.height - SLIDER_HEIGHT_REDUCTION - SLIDING_BLOCK.height();
        int max = this.maxScroll();
        double fraction = max > 0 ? (double) this.scroll / (double) max : 0.0D;
        int x = slider.x + (slider.width - SLIDING_BLOCK.width()) / 2;
        int y = slider.y + SLIDER_HEIGHT_REDUCTION / 2 + (int) Math.round(fraction * (double) travel);
        Rectangle handle = new Rectangle(x, y, SLIDING_BLOCK.width(), SLIDING_BLOCK.height());
        ImageData block = this.draggingSlider
                ? SLIDING_BLOCK_CLICK
                : (handle.contains(mouseX, mouseY) ? SLIDING_BLOCK_HOVERED : SLIDING_BLOCK);
        block.render(graphics, x, y);
    }

    private void dragSliderTo(double mouseY) {
        Rectangle slider = this.sliderTrack();
        int travel = slider.height - SLIDER_HEIGHT_REDUCTION - SLIDING_BLOCK.height();
        int max = this.maxScroll();
        if (travel <= 0 || max <= 0) {
            this.scroll = 0;
            return;
        }
        double fraction = (mouseY - slider.y - SLIDER_HEIGHT_REDUCTION / 2.0D - SLIDING_BLOCK.height() / 2.0D) / (double) travel;
        this.scroll = Mth.clamp((int) Math.round(Mth.clamp(fraction, 0.0D, 1.0D) * (double) max), 0, max);
    }

    private Rectangle sliderTrack() {
        Rectangle panel = this.panel();
        return new Rectangle(panel.x + 95, panel.y + 33, SLIDER.width(), SLIDER.height());
    }

    private void drawClippedText(GuiGraphics graphics, Font font, Component text, int x, int y, int width) {
        graphics.enableScissor(x, y - 1, x + width, y + 10);
        graphics.drawString(font, text, x, y, TEXT_COLOR, false);
        graphics.disableScissor();
    }

    private void addNew() {
        this.editing = true;
        this.editingId = null;
        this.editBox.setValue("");
        this.editBox.setFocused(true);
    }

    private void startRename(RestaurantListMessage.Entry entry) {
        this.editing = true;
        this.editingId = entry.uuid();
        this.editBox.setValue(entry.name());
        this.editBox.setFocused(true);
    }

    private void delete(RestaurantListMessage.Entry entry) {
        NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.DELETE, entry.uuid(), ""));
    }

    private void commit() {
        String name = this.editBox.getValue().trim();
        UUID target = this.editingId;
        this.finishEditing();
        if (target == null) {
            NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.CREATE, null,
                    name.isEmpty() ? this.defaultName() : name));
        } else if (!name.isEmpty()) {
            NetworkHandler.sendToServer(new RestaurantActionMessage(RestaurantActionMessage.Action.RENAME, target, name));
        }
    }

    private void cancelEditing() {
        if (this.editing) {
            this.finishEditing();
        }
    }

    private void finishEditing() {
        this.editing = false;
        this.editingId = null;
        this.editBox.setValue("");
        this.editBox.setFocused(false);
    }

    @Nullable
    private Rectangle editRowRect() {
        if (this.editingId == null) {
            return this.addNewRect();
        }
        List<RestaurantListMessage.Entry> entries = this.listEntries();
        for (int row = 1; row <= SCROLL_ROWS; row++) {
            int index = this.scroll + row - 1;
            if (index < entries.size() && entries.get(index).uuid().equals(this.editingId)) {
                return this.rowRect(row);
            }
        }
        return null;
    }

    private static Rectangle leftButtonRect(Rectangle row) {
        return new Rectangle(row.x + row.width - BUTTON_SIZE * 2 + BUTTON_OFFSET_X,
                row.y + (ROW_HEIGHT - BUTTON_SIZE) / 2 + BUTTON_OFFSET_Y, BUTTON_SIZE, BUTTON_SIZE);
    }

    private static Rectangle rightButtonRect(Rectangle row) {
        return new Rectangle(row.x + row.width - BUTTON_SIZE + BUTTON_OFFSET_X,
                row.y + (ROW_HEIGHT - BUTTON_SIZE) / 2 + BUTTON_OFFSET_Y, BUTTON_SIZE, BUTTON_SIZE);
    }

    private void select(RestaurantListMessage.Entry entry) {
        this.current = new RestaurantKey(entry.uuid(), entry.name());
        NetworkHandler.sendToServer(new BindRestaurantMessage(null, entry.uuid()));
        this.setExpanded(false);
    }

    private void setExpanded(boolean expanded) {
        this.expanded = expanded;
        if (expanded) {
            this.scroll = 0;
        } else {
            this.cancelEditing();
        }
    }

    private void refresh() {
        int version = ClientRestaurantList.version();
        if (version == this.knownVersion) {
            return;
        }
        this.knownVersion = version;
        this.scroll = Mth.clamp(this.scroll, 0, this.maxScroll());
        UUID created = ClientRestaurantList.takeCreated();
        if (created == null) {
            return;
        }
        String name = ClientRestaurantList.nameOf(created);
        if (name == null) {
            return;
        }
        this.current = new RestaurantKey(created, name);
        NetworkHandler.sendToServer(new BindRestaurantMessage(null, created));
        this.setExpanded(false);
    }

    private Component displayName() {
        if (this.current == null || this.current.isEmpty()) {
            return Component.translatable("gui.maid_restaurant.restaurant.none");
        }
        String name = ClientRestaurantList.nameOf(this.current.uuid());
        if (name != null) {
            return Component.literal(name);
        }
        if (ClientRestaurantList.isRemoved(this.current.uuid())
                || (this.currentOwner != null && ClientUtil.isLocalPlayer(this.currentOwner))) {
            return Component.translatable("gui.maid_restaurant.restaurant.deleted");
        }
        return Component.literal(this.current.name());
    }

    private String defaultName() {
        List<RestaurantListMessage.Entry> entries = ClientRestaurantList.entries();
        for (int i = 1; i <= entries.size() + 1; i++) {
            String candidate = Component.translatable("gui.maid_restaurant.restaurant.default_name", i).getString();
            boolean used = false;
            for (RestaurantListMessage.Entry entry : entries) {
                if (entry.name().equals(candidate)) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return candidate;
            }
        }
        return "";
    }

    private List<RestaurantListMessage.Entry> listEntries() {
        return ClientRestaurantList.entries();
    }

    private boolean isCurrent(RestaurantListMessage.Entry entry) {
        return this.current != null && !this.current.isEmpty() && entry.uuid().equals(this.current.uuid());
    }

    private int maxScroll() {
        return Math.max(0, this.listEntries().size() - SCROLL_ROWS);
    }

    private Rectangle panel() {
        return new Rectangle(this.frame.x - 1, this.frame.y - 1, BACKGROUND_DROP.width(), BACKGROUND_DROP.height());
    }

    private Rectangle rowRect(int index) {
        Rectangle panel = this.panel();
        int y = panel.y + PADDING + index * (ROW_HEIGHT + ROW_GAP);
        return new Rectangle(panel.x + PADDING, y, ROW_WIDTH, ROW_HEIGHT);
    }

    private Rectangle addNewRect() {
        Rectangle panel = this.panel();
        return new Rectangle(panel.x + PADDING, panel.y + ADD_NEW_Y, ROW_WIDTH, ROW_HEIGHT);
    }
}
