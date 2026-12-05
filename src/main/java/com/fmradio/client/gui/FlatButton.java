package com.fmradio.client.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/**
 * A flat, dark button that matches the radio's little wooden panel. Vanilla
 * buttons look out of place in a 1980s boombox.
 */
public class FlatButton extends ClickableWidget {
    private final Runnable action;
    private int baseColor = 0xFF3A2A1D;
    private int hoverColor = 0xFF4E3826;
    private int borderColor = 0xFF6B4A2F;
    private int textColor = 0xFFE8D9C0;

    public FlatButton(int x, int y, int width, int height, Text message, Runnable action) {
        super(x, y, width, height, message);
        this.action = action;
    }

    public FlatButton setTextColor(int color) {
        this.textColor = color;
        return this;
    }

    public FlatButton setBaseColor(int color) {
        this.baseColor = color;
        return this;
    }

    @Override
    protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        int background = isHovered() ? hoverColor : baseColor;
        context.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), background);
        context.drawBorder(getX(), getY(), getWidth(), getHeight(), borderColor);
        context.drawCenteredTextWithShadow(
                MinecraftClient.getInstance().textRenderer,
                getMessage(),
                getX() + getWidth() / 2,
                getY() + (getHeight() - 8) / 2,
                textColor
        );
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        action.run();
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
