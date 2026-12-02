package com.mastermarisa.maid_restaurant.client.gui.widget;

import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.CookingGuideItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@OnlyIn(Dist.CLIENT)
public class GuideSelectOverlay extends UIElement {
    private static final ImageData CLIP_BOARD = new ImageData("textures/gui/clipboard1.png", 0, 0, 240, 120, 240, 120);
    private static final Color BG = new Color(0, 0, 0, 128);

    private final List<Slot> slots;
    private final Consumer<RecipeNode> callback;
    public boolean active;

    public GuideSelectOverlay(Inventory inventory, Consumer<RecipeNode> callback) {
        super(new Rectangle(240, 120));
        this.slots = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            this.slots.add(new Slot(inventory, i));
        }
        this.callback = callback;
        this.resize();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY) {
        super.render(graphics, mouseX, mouseY);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        {
            pose.translate(0, 0, 400);
            var window = Minecraft.getInstance().getWindow();
            graphics.fill(0, 0, window.getGuiScaledWidth(), window.getGuiScaledHeight(), BG.getRGB());
            CLIP_BOARD.renderCentered(graphics, getScreenCenterX() - 15, getScreenCenterY());
            for (Slot slot : slots) {
                slot.render(graphics, mouseX, mouseY);
            }
        }
        pose.popPose();
    }

    @Override
    public boolean onMouseClicked(double mouseX, double mouseY, int button) {
        for (Slot slot : slots) {
            if (slot.frame.contains(mouseX, mouseY)) {
                ItemStack stack = slot.getItem();
                if (stack.is(ModItems.COOKING_GUIDE.get()) && CookingGuideItem.hasRecipe(stack)) {
                    CompoundTag tag = CookingGuideItem.getRecipeRoot(slot.getItem());
                    RecipeNode root = tag.isEmpty() ? new RecipeNode() : RecipeNode.fromNBT(tag);
                    this.callback.accept(root);
                    this.active = false;
                    return true;
                }
            }
        }
        return super.onMouseClicked(mouseX, mouseY, button);
    }

    public void resize() {
        this.setCenter(getScreenCenterX(), getScreenCenterY());

        for (int j = 0; j < 3; j++) {
            for (int i = 0; i < 9; i++) {
                Slot slot = this.slots.get(i + (j + 1) * 9);
                slot.setMinX(frame.x + 41 + i * 18);
                slot.setMinY(frame.y + 20 + j * 18);
            }
        }

        for (int i = 0; i < 9; i++) {
            Slot slot = this.slots.get(i);
            slot.setMinX(frame.x + 41 + i * 18);
            slot.setMinY(frame.y + 85);
        }
    }

    private static int getScreenCenterX() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2;
    }

    private static int getScreenCenterY() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight() / 2;
    }

    private static class Slot extends UIElement {
        private static final Color HIGHLIGHT = new Color(255, 255, 255, 64);
        private final Inventory inventory;
        private final int index;

        public Slot(Inventory inventory, int index) {
            super(new Rectangle(16, 16));
            this.inventory = inventory;
            this.index = index;
        }

        public ItemStack getItem() {
            return this.inventory.getItem(this.index);
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY) {
            super.render(graphics, mouseX, mouseY);
            graphics.renderItem(this.inventory.getItem(this.index), frame.x, frame.y);
            graphics.renderItemDecorations(Minecraft.getInstance().font, this.inventory.getItem(this.index), frame.x, frame.y);
            if (frame.contains(mouseX, mouseY)) {
                PoseStack pose = graphics.pose();
                pose.pushPose();
                {
                    pose.translate(0, 0, 200);
                    graphics.fill(frame.x, frame.y, getMaxX(), getMaxY(), HIGHLIGHT.getRGB());
                }
                pose.popPose();
            }
        }
    }
}
