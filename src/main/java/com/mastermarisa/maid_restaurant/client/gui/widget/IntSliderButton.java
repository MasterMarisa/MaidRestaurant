package com.mastermarisa.maid_restaurant.client.gui.widget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

@OnlyIn(Dist.CLIENT)
public class IntSliderButton extends AbstractSliderButton {
    private static final int BORDER_COLOR = 0xFF5A4A42;
    private static final int BORDER_HOVER_COLOR = 0xFFB29487;
    private static final int TRACK_COLOR = 0xFF3C312C;
    private static final int HANDLE_COLOR = 0xFFB29487;
    private static final int TEXT_COLOR = 0xFFB29487;
    private static final int HANDLE_WIDTH = 4;

    private final int min;
    private final int max;
    @Nullable
    private final IntFunction<Component> formatter;
    @Nullable
    private final IntConsumer onChanged;
    private int notified;

    public IntSliderButton(int x, int y, int width, int height, int min, int max, int value,
                           @Nullable IntFunction<Component> formatter, @Nullable IntConsumer onChanged) {
        super(x, y, width, height, Component.empty(), ratio(Mth.clamp(value, min, max), min, max));
        this.min = min;
        this.max = max;
        this.formatter = formatter;
        this.onChanged = onChanged;
        this.notified = Mth.clamp(value, min, max);
        this.updateMessage();
    }

    private static double ratio(int value, int min, int max) {
        return max <= min ? 0.0D : (double) (value - min) / (double) (max - min);
    }

    public int getIntValue() {
        if (this.max <= this.min) {
            return this.min;
        }
        return Mth.clamp(this.min + (int) Math.round(this.value * (double) (this.max - this.min)), this.min, this.max);
    }

    public void setIntValue(int value) {
        this.value = ratio(Mth.clamp(value, this.min, this.max), this.min, this.max);
        this.notified = this.getIntValue();
        this.updateMessage();
    }

    @Override
    protected void applyValue() {
        int value = this.getIntValue();
        if (value == this.notified) {
            return;
        }
        this.notified = value;
        if (this.onChanged != null) {
            this.onChanged.accept(value);
        }
    }

    @Override
    protected void updateMessage() {
        this.setMessage(this.formatter == null ? Component.empty() : this.formatter.apply(this.getIntValue()));
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = this.getX();
        int y = this.getY();
        int width = this.getWidth();
        int height = this.getHeight();

        graphics.fill(x, y, x + width, y + height, this.isHovered ? BORDER_HOVER_COLOR : BORDER_COLOR);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, TRACK_COLOR);

        int travel = Math.max(0, width - 2 - HANDLE_WIDTH);
        int handleX = x + 1 + (int) Math.round(this.value * (double) travel);
        graphics.fill(handleX, y + 1, handleX + HANDLE_WIDTH, y + height - 1, HANDLE_COLOR);

        graphics.drawCenteredString(Minecraft.getInstance().font, this.getMessage(),
                x + width / 2, y + (height - 8) / 2, TEXT_COLOR);
    }
}
