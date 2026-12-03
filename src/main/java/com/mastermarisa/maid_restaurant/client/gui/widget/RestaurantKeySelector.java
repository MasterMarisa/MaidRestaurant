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
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.awt.*;
import java.util.List;
import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public class RestaurantKeySelector extends UIElement {
    public interface Actions {
        void onSelect(UUID restaurant);

        void onCreate(String name);

        void onRename(UUID restaurant, String name);

        void onDelete(UUID restaurant);
    }

    public record Palette(Color text, Color background, Color field, Color active, Color hover, Color muted) {
    }

    public static final Palette DEFAULT = new Palette(
            new Color(178, 148, 135),
            new Color(30, 24, 21, 240),
            new Color(48, 40, 36),
            new Color(90, 72, 64),
            new Color(255, 255, 255, 32),
            new Color(120, 120, 120));

    public static final Palette BLUE = new Palette(
            new Color(203, 215, 255),
            new Color(60, 76, 148, 245),
            new Color(87, 104, 177),
            new Color(116, 138, 210),
            new Color(255, 255, 255, 48),
            new Color(150, 166, 220));

    private enum Mode {
        NONE, EDIT
    }

    private static final int ROW_HEIGHT = 16;
    private static final int BUTTON_WIDTH = 16;
    private static final int MAX_NAME_LENGTH = 30;
    private static final String DELETE = "×";
    /**
     * Items are drawn by {@link GuiGraphics#renderItem} at a z offset of 150 (and container slots add another 100), so a
     * panel drawn at the default z of 0 would be depth-rejected where a slot overlaps it. Lifting the expanded dropdown
     * keeps it above the item layers while staying below the vanilla tooltip layer.
     */
    private static final float POPUP_Z = 300.0F;
    private static final ImageData PENCIL = new ImageData("textures/gui/pencil.png", 0, 0, 12, 12, 12, 12);

    private final Actions actions;
    private final Palette palette;
    private final int maxRows;
    private final EditBox editBox;
    private boolean expanded;
    private int scroll;
    private Mode mode = Mode.NONE;
    @Nullable
    private UUID editing;
    private int knownVersion;
    @Nullable
    private RestaurantKey current;
    @Nullable
    private UUID currentOwner;
    @Nullable
    private UUID pendingSelect;
    private int pendingTicks;
    @Nullable
    private Component hoverTooltip;

    public RestaurantKeySelector(Rectangle field, int maxRows, Actions actions) {
        this(field, maxRows, actions, DEFAULT);
    }

    public RestaurantKeySelector(Rectangle field, int maxRows, Actions actions, Palette palette) {
        super(field);
        this.actions = actions;
        this.palette = palette;
        this.maxRows = Math.max(3, maxRows);
        this.editBox = new EditBox(Minecraft.getInstance().font, field.x + 2, field.y + 1, field.width - 4, 14, Component.empty());
        this.editBox.setMaxLength(MAX_NAME_LENGTH);
        this.editBox.setBordered(false);
        this.editBox.setTextColor(palette.text().getRGB());
        this.editBox.setCanLoseFocus(false);
        this.knownVersion = ClientRestaurantList.version();
    }

    public void setCurrent(@Nullable RestaurantKey restaurant, @Nullable UUID owner) {
        if (this.pendingSelect != null) {
            if (restaurant == null || !this.pendingSelect.equals(restaurant.uuid())) {
                return;
            }
            this.pendingSelect = null;
        }
        this.current = restaurant;
        this.currentOwner = owner;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY) {
        this.refresh();
        this.hoverTooltip = null;
        Font font = Minecraft.getInstance().font;

        boolean hovered = this.frame.contains(mouseX, mouseY);
        graphics.fill(this.frame.x, this.frame.y, this.frame.x + this.frame.width, this.frame.y + this.frame.height,
                this.expanded ? this.palette.active().getRGB() : hovered ? this.palette.hover().getRGB() : this.palette.field().getRGB());
        graphics.drawString(font, this.displayName(), this.frame.x + 3, this.frame.y + 3, this.palette.text().getRGB(), false);

        int arrowX = this.frame.x + this.frame.width - 8;
        int arrowY = this.frame.y + 5;
        for (int i = 0; i < 3; i++) {
            graphics.fill(arrowX + i, arrowY + i, arrowX + 5 - i, arrowY + i + 1, this.palette.text().getRGB());
        }

        if (!this.expanded) {
            graphics.fill(this.frame.x, this.frame.y + this.frame.height - 1,
                    this.frame.x + this.frame.width, this.frame.y + this.frame.height, this.palette.text().getRGB());
            return;
        }

        Rectangle panel = this.panel();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, POPUP_Z);
        graphics.fill(panel.x, panel.y, panel.x + panel.width, panel.y + panel.height, this.palette.background().getRGB());
        graphics.fill(panel.x, panel.y, panel.x + panel.width, panel.y + 1, this.palette.text().getRGB());
        graphics.fill(panel.x, panel.y + panel.height - 1, panel.x + panel.width, panel.y + panel.height, this.palette.text().getRGB());
        graphics.fill(panel.x, panel.y, panel.x + 1, panel.y + panel.height, this.palette.text().getRGB());
        graphics.fill(panel.x + panel.width - 1, panel.y, panel.x + panel.width, panel.y + panel.height, this.palette.text().getRGB());

        List<RestaurantListMessage.Entry> entries = ClientRestaurantList.entries();
        int last = Math.min(entries.size(), this.scroll + this.visibleRows());
        for (int index = this.scroll; index < last; index++) {
            this.renderEntry(graphics, index, entries.get(index), mouseX, mouseY);
        }
        int createIndex = entries.size();
        if (createIndex >= this.scroll && createIndex < this.scroll + this.visibleRows()) {
            this.renderCreateRow(graphics, createIndex, mouseX, mouseY);
        }
        graphics.pose().popPose();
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

        List<RestaurantListMessage.Entry> entries = ClientRestaurantList.entries();
        int last = Math.min(this.rowCount(), this.scroll + this.visibleRows());
        for (int index = this.scroll; index < last; index++) {
            Rectangle row = this.rowRect(index);
            if (!row.contains(mouseX, mouseY)) {
                continue;
            }
            if (index == entries.size()) {
                if (this.mode == Mode.EDIT && this.editing == null) {
                    if (pencilRect(row).contains(mouseX, mouseY)) {
                        this.commit();
                    } else if (crossRect(row).contains(mouseX, mouseY)) {
                        this.cancelEditing();
                    }
                } else {
                    this.startCreate();
                }
                return true;
            }
            RestaurantListMessage.Entry entry = entries.get(index);
            if (this.mode == Mode.EDIT && entry.uuid().equals(this.editing)) {
                if (pencilRect(row).contains(mouseX, mouseY)) {
                    this.commit();
                } else if (crossRect(row).contains(mouseX, mouseY)) {
                    this.cancelEditing();
                }
                return true;
            }
            if (crossRect(row).contains(mouseX, mouseY)) {
                this.actions.onDelete(entry.uuid());
            } else if (pencilRect(row).contains(mouseX, mouseY)) {
                this.startRename(entry);
            } else {
                this.current = new RestaurantKey(entry.uuid(), entry.name());
                this.pendingSelect = entry.uuid();
                this.pendingTicks = 20;
                this.actions.onSelect(entry.uuid());
                this.setExpanded(false);
            }
            return true;
        }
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

    public static Actions defaultActions(@Nullable BlockPos pos) {
        return defaultActions(pos, null);
    }

    public static Actions defaultActions(@Nullable BlockPos pos, @Nullable Runnable afterSelect) {
        return new Actions() {
            @Override
            public void onSelect(UUID restaurant) {
                NetworkHandler.sendToServer(new BindRestaurantMessage(pos, restaurant));
                if (afterSelect != null) {
                    afterSelect.run();
                }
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
        };
    }

    public void tick() {
        if (this.pendingTicks > 0 && --this.pendingTicks == 0) {
            this.pendingSelect = null;
        }
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.mode != Mode.NONE) {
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
        if (this.mode == Mode.NONE) {
            return false;
        }
        return this.editBox.charTyped(codePoint, modifiers);
    }

    public boolean isMouseOver(double mouseX, double mouseY) {
        return this.frame.contains(mouseX, mouseY) || (this.expanded && this.panel().contains(mouseX, mouseY));
    }

    private void refresh() {
        int version = ClientRestaurantList.version();
        if (version == this.knownVersion) {
            return;
        }
        this.knownVersion = version;
        this.scroll = Mth.clamp(this.scroll, 0, this.maxScroll());
        UUID created = ClientRestaurantList.takeCreated();
        if (created != null) {
            this.actions.onSelect(created);
        }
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

    private void renderEntry(GuiGraphics graphics, int index, RestaurantListMessage.Entry entry, int mouseX, int mouseY) {
        Rectangle row = this.rowRect(index);
        if (this.mode == Mode.EDIT && entry.uuid().equals(this.editing)) {
            this.renderEditRow(graphics, row, mouseX, mouseY);
            return;
        }
        boolean bound = this.current != null && entry.uuid().equals(this.current.uuid());
        if (bound) {
            graphics.fill(row.x, row.y, row.x + row.width, row.y + row.height, this.palette.active().getRGB());
        } else if (row.contains(mouseX, mouseY)) {
            graphics.fill(row.x, row.y, row.x + row.width, row.y + row.height, this.palette.hover().getRGB());
        }
        Rectangle pencil = pencilRect(row);
        Rectangle cross = crossRect(row);
        int textX = row.x + 6;
        graphics.enableScissor(textX, row.y, pencil.x - 2, row.y + ROW_HEIGHT);
        graphics.drawString(Minecraft.getInstance().font, entry.name(), textX, row.y + 4, this.palette.text().getRGB(), false);
        graphics.disableScissor();
        if (pencil.contains(mouseX, mouseY)) {
            graphics.fill(pencil.x, pencil.y, pencil.x + pencil.width, pencil.y + pencil.height, this.palette.hover().getRGB());
        }
        PENCIL.render(graphics, pencil.x + 2, pencil.y + 2);
        this.drawGlyph(graphics, cross, DELETE, 1, 5, mouseX, mouseY);
        if (pencil.contains(mouseX, mouseY)) {
            this.hoverTooltip = Component.translatable("gui.maid_restaurant.restaurant.rename");
        } else if (cross.contains(mouseX, mouseY)) {
            this.hoverTooltip = Component.translatable("gui.maid_restaurant.restaurant.delete");
        }
    }

    private void renderEditRow(GuiGraphics graphics, Rectangle row, int mouseX, int mouseY) {
        graphics.fill(row.x, row.y, row.x + row.width, row.y + row.height, this.palette.active().getRGB());
        this.editBox.setX(row.x + 6);
        this.editBox.setY(row.y + 4);
        this.editBox.setWidth(row.width - BUTTON_WIDTH * 2 - 8);
        this.editBox.render(graphics, mouseX, mouseY, 0.0F);
        Rectangle pencil = pencilRect(row);
        if (pencil.contains(mouseX, mouseY)) {
            graphics.fill(pencil.x, pencil.y, pencil.x + pencil.width, pencil.y + pencil.height, this.palette.hover().getRGB());
        }
        PENCIL.render(graphics, pencil.x + 2, pencil.y + 2);
        Rectangle cross = crossRect(row);
        this.drawGlyph(graphics, cross, DELETE, 1, 5, mouseX, mouseY);
        if (pencil.contains(mouseX, mouseY)) {
            this.hoverTooltip = Component.translatable("gui.maid_restaurant.restaurant.confirm");
        } else if (cross.contains(mouseX, mouseY)) {
            this.hoverTooltip = Component.translatable("gui.maid_restaurant.restaurant.cancel");
        }
    }

    private void renderCreateRow(GuiGraphics graphics, int index, int mouseX, int mouseY) {
        Rectangle row = this.rowRect(index);
        if (this.mode == Mode.EDIT && this.editing == null) {
            this.renderEditRow(graphics, row, mouseX, mouseY);
            return;
        }
        Component label = Component.translatable("gui.maid_restaurant.restaurant.new");
        Font font = Minecraft.getInstance().font;
        boolean hovered = row.contains(mouseX, mouseY);
        if (hovered) {
            graphics.fill(row.x, row.y, row.x + row.width, row.y + row.height, this.palette.hover().getRGB());
            this.hoverTooltip = Component.translatable("gui.maid_restaurant.restaurant.create");
        }
        graphics.drawString(font, label, row.x + (row.width - font.width(label)) / 2, row.y + 4,
                hovered ? this.palette.text().getRGB() : this.palette.muted().getRGB(), false);
    }

    private void drawGlyph(GuiGraphics graphics, Rectangle button, String glyph, int xOffset, int yOffset,
                           int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        boolean hovered = button.contains(mouseX, mouseY);
        if (hovered) {
            graphics.fill(button.x, button.y, button.x + button.width, button.y + button.height, this.palette.hover().getRGB());
        }
        graphics.drawString(font, glyph, button.x + (button.width - font.width(glyph)) / 2 + xOffset,
                button.y + yOffset, hovered ? this.palette.text().getRGB() : this.palette.muted().getRGB(), false);
    }

    private void setExpanded(boolean expanded) {
        this.expanded = expanded;
        if (expanded) {
            this.scroll = 0;
        } else {
            this.cancelEditing();
        }
    }

    private void startCreate() {
        this.mode = Mode.EDIT;
        this.editing = null;
        this.editBox.setValue("");
        this.editBox.setFocused(true);
    }

    private void startRename(RestaurantListMessage.Entry entry) {
        this.mode = Mode.EDIT;
        this.editing = entry.uuid();
        this.editBox.setValue(entry.name());
        this.editBox.setFocused(true);
    }

    private void commit() {
        UUID target = this.editing;
        String name = this.editBox.getValue().trim();
        this.finishEditing();
        if (target == null) {
            this.actions.onCreate(name.isEmpty() ? this.defaultName() : name);
        } else if (!name.isEmpty()) {
            this.actions.onRename(target, name);
        }
    }

    private void cancelEditing() {
        if (this.mode != Mode.NONE) {
            this.finishEditing();
        }
    }

    private void finishEditing() {
        this.mode = Mode.NONE;
        this.editing = null;
        this.editBox.setValue("");
        this.editBox.setFocused(false);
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

    private int rowCount() {
        return ClientRestaurantList.entries().size() + 1;
    }

    private int visibleRows() {
        return Math.min(this.rowCount(), this.maxRows);
    }

    private int maxScroll() {
        return Math.max(0, this.rowCount() - this.visibleRows());
    }

    private Rectangle panel() {
        int height = this.visibleRows() * ROW_HEIGHT + 2;
        return new Rectangle(this.frame.x, this.frame.y + this.frame.height, this.frame.width, height);
    }

    private Rectangle rowRect(int index) {
        Rectangle panel = this.panel();
        int y = panel.y + 1 + (index - this.scroll) * ROW_HEIGHT;
        return new Rectangle(panel.x + 1, y, panel.width - 2, ROW_HEIGHT);
    }

    private static Rectangle pencilRect(Rectangle row) {
        return new Rectangle(row.x + row.width - BUTTON_WIDTH * 2, row.y, BUTTON_WIDTH, ROW_HEIGHT);
    }

    private static Rectangle crossRect(Rectangle row) {
        return new Rectangle(row.x + row.width - BUTTON_WIDTH, row.y, BUTTON_WIDTH, ROW_HEIGHT);
    }
}
