package com.mastermarisa.maid_restaurant.uitls;

import com.mastermarisa.maid_restaurant.core.recipe.IngredientStack;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;

@OnlyIn(Dist.CLIENT)
public class RenderUtil {
    public static void renderThickAABB(PoseStack poseStack, VertexConsumer consumer, AABB aabb,
                                       float thickness, float[] color) {
        renderThickAABB(poseStack, consumer, aabb, thickness, color[0], color[1], color[2], color[3]);
    }

    public static void renderThickAABB(PoseStack poseStack, VertexConsumer consumer, AABB aabb,
                                       float thickness, float r, float g, float b, float a) {

        float t = thickness / 2.0F;

        double minX = aabb.minX;
        double minY = aabb.minY;
        double minZ = aabb.minZ;
        double maxX = aabb.maxX;
        double maxY = aabb.maxY;
        double maxZ = aabb.maxZ;

        // 1.21.1 passes the whole pose around: VertexConsumer#addVertex/setNormal take a PoseStack.Pose.
        PoseStack.Pose pose = poseStack.last();

        renderFilledBox(consumer, pose, minX - t, maxX + t, minY - t, minY + t, minZ - t, minZ + t, r, g, b, a);
        renderFilledBox(consumer, pose, minX - t, maxX + t, minY - t, minY + t, maxZ - t, maxZ + t, r, g, b, a);
        renderFilledBox(consumer, pose, minX - t, maxX + t, maxY - t, maxY + t, minZ - t, minZ + t, r, g, b, a);
        renderFilledBox(consumer, pose, minX - t, maxX + t, maxY - t, maxY + t, maxZ - t, maxZ + t, r, g, b, a);

        renderFilledBox(consumer, pose, minX - t, minX + t, minY - t, maxY + t, minZ - t, minZ + t, r, g, b, a);
        renderFilledBox(consumer, pose, minX - t, minX + t, minY - t, maxY + t, maxZ - t, maxZ + t, r, g, b, a);
        renderFilledBox(consumer, pose, maxX - t, maxX + t, minY - t, maxY + t, minZ - t, minZ + t, r, g, b, a);
        renderFilledBox(consumer, pose, maxX - t, maxX + t, minY - t, maxY + t, maxZ - t, maxZ + t, r, g, b, a);

        renderFilledBox(consumer, pose, minX - t, minX + t, minY - t, minY + t, minZ - t, maxZ + t, r, g, b, a);
        renderFilledBox(consumer, pose, minX - t, minX + t, maxY - t, maxY + t, minZ - t, maxZ + t, r, g, b, a);
        renderFilledBox(consumer, pose, maxX - t, maxX + t, minY - t, minY + t, minZ - t, maxZ + t, r, g, b, a);
        renderFilledBox(consumer, pose, maxX - t, maxX + t, maxY - t, maxY + t, minZ - t, maxZ + t, r, g, b, a);
    }

    private static final int FULL_BRIGHT = LightTexture.FULL_BRIGHT;

    private static void renderFilledBox(VertexConsumer consumer, PoseStack.Pose pose,
                                        double minX, double maxX, double minY, double maxY, double minZ, double maxZ,
                                        float red, float green, float blue, float alpha) {
        float x0 = (float) minX;
        float x1 = (float) maxX;
        float y0 = (float) minY;
        float y1 = (float) maxY;
        float z0 = (float) minZ;
        float z1 = (float) maxZ;

        vertex(consumer, pose, x0, y0, z0, 0, 0, red, green, blue, alpha, 0.0F, -1.0F, 0.0F);
        vertex(consumer, pose, x1, y0, z0, 0, 1, red, green, blue, alpha, 0.0F, -1.0F, 0.0F);
        vertex(consumer, pose, x1, y0, z1, 1, 1, red, green, blue, alpha, 0.0F, -1.0F, 0.0F);
        vertex(consumer, pose, x0, y0, z1, 1, 0, red, green, blue, alpha, 0.0F, -1.0F, 0.0F);

        vertex(consumer, pose, x0, y1, z1, 0, 0, red, green, blue, alpha, 0.0F, 1.0F, 0.0F);
        vertex(consumer, pose, x1, y1, z1, 0, 1, red, green, blue, alpha, 0.0F, 1.0F, 0.0F);
        vertex(consumer, pose, x1, y1, z0, 1, 1, red, green, blue, alpha, 0.0F, 1.0F, 0.0F);
        vertex(consumer, pose, x0, y1, z0, 1, 0, red, green, blue, alpha, 0.0F, 1.0F, 0.0F);

        vertex(consumer, pose, x0, y0, z0, 0, 0, red, green, blue, alpha, 0.0F, 0.0F, -1.0F);
        vertex(consumer, pose, x0, y1, z0, 0, 1, red, green, blue, alpha, 0.0F, 0.0F, -1.0F);
        vertex(consumer, pose, x1, y1, z0, 1, 1, red, green, blue, alpha, 0.0F, 0.0F, -1.0F);
        vertex(consumer, pose, x1, y0, z0, 1, 0, red, green, blue, alpha, 0.0F, 0.0F, -1.0F);

        vertex(consumer, pose, x1, y0, z1, 0, 0, red, green, blue, alpha, 0.0F, 0.0F, 1.0F);
        vertex(consumer, pose, x1, y1, z1, 0, 1, red, green, blue, alpha, 0.0F, 0.0F, 1.0F);
        vertex(consumer, pose, x0, y1, z1, 1, 1, red, green, blue, alpha, 0.0F, 0.0F, 1.0F);
        vertex(consumer, pose, x0, y0, z1, 1, 0, red, green, blue, alpha, 0.0F, 0.0F, 1.0F);

        vertex(consumer, pose, x0, y0, z1, 0, 0, red, green, blue, alpha, -1.0F, 0.0F, 0.0F);
        vertex(consumer, pose, x0, y1, z1, 0, 1, red, green, blue, alpha, -1.0F, 0.0F, 0.0F);
        vertex(consumer, pose, x0, y1, z0, 1, 1, red, green, blue, alpha, -1.0F, 0.0F, 0.0F);
        vertex(consumer, pose, x0, y0, z0, 1, 0, red, green, blue, alpha, -1.0F, 0.0F, 0.0F);

        vertex(consumer, pose, x1, y0, z0, 0, 0, red, green, blue, alpha, 1.0F, 0.0F, 0.0F);
        vertex(consumer, pose, x1, y1, z0, 0, 1, red, green, blue, alpha, 1.0F, 0.0F, 0.0F);
        vertex(consumer, pose, x1, y1, z1, 1, 1, red, green, blue, alpha, 1.0F, 0.0F, 0.0F);
        vertex(consumer, pose, x1, y0, z1, 1, 0, red, green, blue, alpha, 1.0F, 0.0F, 0.0F);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z,
                               float u, float v, float red, float green, float blue, float alpha,
                               float normalX, float normalY, float normalZ) {
        consumer.addVertex(pose, x, y, z)
                .setColor(red, green, blue, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT)
                .setNormal(pose, normalX, normalY, normalZ);
    }

    public static void renderIngredientStack(GuiGraphics graphics, int x, int y,
                                             IngredientStack stack, long gameTime, int interval) {
        renderIngredientStack(graphics, x, y, stack, gameTime, interval, Color.WHITE.getRGB(), true);
    }

    public static void renderIngredientStack(GuiGraphics graphics, int x, int y, IngredientStack stack,
                                             long gameTime, int interval, int color, boolean shadowed) {
        if (stack.getItems().length == 0) {
            return;
        }
        ItemStack[] items = stack.getItems();
        int index = Math.toIntExact(gameTime / interval) % items.length;
        ItemStack itemStack = items[index].copyWithCount(1);
        Font font = Minecraft.getInstance().font;
        drawCenteredString(graphics, font, "x" + stack.getCount(), x + 16, y + 13, 200, 0.6F, color, shadowed);
        graphics.renderFakeItem(itemStack, x, y);
        graphics.renderItemDecorations(font, itemStack, x, y);
    }

    public static void drawCenteredString(GuiGraphics graphics, Font font, String text,
                                          int x, int y, int z, float scale, int color) {
        drawCenteredString(graphics, font, text, x, y, z, scale, color, true);
    }

    public static void drawCenteredString(GuiGraphics graphics, Font font, String text,
                                          int x, int y, int z, float scale, int color, boolean shadowed) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        {
            pose.translate(x, y, z);
            pose.scale(scale, scale, 1);
            graphics.drawString(font, text, -font.width(text) / 2, 0, color, shadowed);
        }
        pose.popPose();
    }

    public static void drawString(GuiGraphics graphics, Font font, Component component,
                                  int x, int y, float scale, int color, boolean dropShadow) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        {
            pose.translate(x, y, 0);
            pose.scale(scale, scale, 1);
            graphics.drawString(font, component, 0, 0, color, dropShadow);
        }
        pose.popPose();
    }

    public static void drawString(GuiGraphics graphics, Font font, Component component,
                                  int x, int y, float scale, int color) {
        drawString(graphics, font, component, x, y, scale, color, false);
    }

    public static void renderIngredient(GuiGraphics graphics, Ingredient ingredient,
                                        int x, int y, long gameTime, int interval) {
        if (ingredient.getItems().length == 0) {
            return;
        }
        ItemStack[] items = ingredient.getItems();
        int index = Math.toIntExact(gameTime / interval) % items.length;
        ItemStack itemStack = items[index].copyWithCount(1);
        graphics.renderItem(itemStack, x, y);
    }

    public static void fill(GuiGraphics graphics, Rectangle frame, int color) {
        graphics.fill(frame.x, frame.y, frame.x + frame.width, frame.y + frame.height, color);
    }
}
