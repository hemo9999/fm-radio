package com.fmradio.client.gui;

import com.fmradio.client.RadioManager;
import com.fmradio.config.Station;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * The tuning screen: an amber LCD, a preset list and the essential knobs.
 */
public class RadioScreen extends Screen {
    private static final int WIDTH = 360;
    private static final int HEIGHT = 240;
    private static final int LIST_WIDTH = 124;
    private static final int ROW_HEIGHT = 24;
    private static final int VISIBLE_ROWS = 8;

    private final RadioManager radio = RadioManager.get();
    private int left;
    private int top;
    private int displayX;
    private int displayY;
    private int displayWidth;
    private int displayHeight;
    private int listX;
    private int listY;
    private int scroll;
    private FlatButton powerButton;
    private SliderWidget volumeSlider;

    public RadioScreen() {
        super(Text.translatable("gui.fmradio.title"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        displayX = left + 12;
        displayY = top + 26;
        displayWidth = 200;
        displayHeight = 92;
        listX = left + 224;
        listY = top + 26;
        scroll = MathHelper.clamp(
                radio.getSelectedIndex() - 2,
                0,
                Math.max(0, radio.getStations().size() - VISIBLE_ROWS)
        );

        addDrawableChild(new FlatButton(left + 12, top + 124, 32, 20, Text.literal("<"), () -> step(-1)));
        powerButton = new FlatButton(left + 48, top + 124, 92, 20, Text.empty(), () -> {
            radio.togglePower();
            updateButton();
        });
        addDrawableChild(powerButton);
        addDrawableChild(new FlatButton(left + 144, top + 124, 32, 20, Text.literal(">"), () -> step(1)));
        addDrawableChild(new FlatButton(left + 180, top + 124, 32, 20, Text.literal("R"), () -> {
            radio.reloadStations();
            scroll = MathHelper.clamp(
                    radio.getSelectedIndex() - 2,
                    0,
                    Math.max(0, radio.getStations().size() - VISIBLE_ROWS)
            );
        }));
        addDrawableChild(new FlatButton(left + WIDTH - 28, top + 6, 18, 18, Text.literal("X"), this::close));

        volumeSlider = new SliderWidget(left + 12, top + 152, 200, 20, Text.empty(), radio.getVolume()) {
            @Override
            protected void applyValue() {
                radio.setVolume((float) value);
            }

            @Override
            protected void updateMessage() {
                setMessage(Text.translatable("gui.fmradio.volume", Math.round(value * 100.0)));
            }
        };
        addDrawableChild(volumeSlider);
        updateButton();
    }

    private void updateButton() {
        if (powerButton == null) {
            return;
        }
        boolean on = radio.isPowered();
        Text label;
        if (on && radio.getState() == RadioManager.State.ERROR) {
            label = Text.translatable("gui.fmradio.power.retry");
        } else {
            label = Text.translatable(on ? "gui.fmradio.power.on" : "gui.fmradio.power.off");
        }
        powerButton.setMessage(label);
        powerButton.setTextColor(on ? 0xFFFFD27A : 0xFFE8D9C0);
        powerButton.setBaseColor(on ? 0xFF6E2A1B : 0xFF3A2A1D);
    }

    private void step(int delta) {
        if (radio.getStations().isEmpty()) {
            return;
        }
        radio.select(radio.getSelectedIndex() + delta);
        ensureSelectedVisible();
        updateButton();
    }

    private void ensureSelectedVisible() {
        int selected = radio.getSelectedIndex();
        int maxScroll = Math.max(0, radio.getStations().size() - VISIBLE_ROWS);
        if (selected < scroll) {
            scroll = selected;
        } else if (selected >= scroll + VISIBLE_ROWS) {
            scroll = selected - VISIBLE_ROWS + 1;
        }
        scroll = MathHelper.clamp(scroll, 0, maxScroll);
    }

    @Override
    public void tick() {
        updateButton();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawDisplay(context);
        drawStationList(context, mouseX, mouseY);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x99000000);
        drawPanel(context);
    }

    private void drawPanel(DrawContext context) {
        context.fill(left + 3, top + 3, left + WIDTH + 3, top + HEIGHT + 3, 0x66000000);
        context.fill(left, top, left + WIDTH, top + HEIGHT, 0xFF241A12);
        context.drawBorder(left, top, WIDTH, HEIGHT, 0xFF6B4A2F);
        context.drawBorder(left + 1, top + 1, WIDTH - 2, HEIGHT - 2, 0xFF3A2A1D);

        context.drawText(textRenderer, title, left + 12, top + 7, 0xFFFFC24A, false);
        String subtitle = Text.translatable("gui.fmradio.subtitle").getString();
        int titleWidth = textRenderer.getWidth(title.getString());
        context.drawText(textRenderer, subtitle, left + 20 + titleWidth, top + 8, 0xFF8A7A66, false);
        context.fill(left + 8, top + 18, left + WIDTH - 8, top + 19, 0xFF3A2A1D);

        context.fill(displayX, displayY, displayX + displayWidth, displayY + displayHeight, 0xFF0A1206);
        context.drawBorder(displayX, displayY, displayWidth, displayHeight, 0xFF5A6B2F);
        context.fill(displayX + 2, displayY + 2, displayX + displayWidth - 2, displayY + 3, 0x335A6B2F);

        context.drawText(textRenderer, Text.translatable("gui.fmradio.stations"), listX, listY - 20, 0xFF8A7A66, false);
        context.drawText(
                textRenderer,
                textRenderer.trimToWidth(Text.translatable("gui.fmradio.config_hint").getString(), displayWidth),
                left + 12,
                top + 180,
                0xFF8A7A66,
                false
        );
        context.drawText(
                textRenderer,
                textRenderer.trimToWidth(Text.translatable("gui.fmradio.mp3_hint").getString(), displayWidth),
                left + 12,
                top + 194,
                0xFF6E6152,
                false
        );
        context.drawText(
                textRenderer,
                textRenderer.trimToWidth(Text.translatable("gui.fmradio.footer").getString(), WIDTH - 24),
                left + 12,
                top + HEIGHT - 14,
                0xFF5E5245,
                false
        );
    }

    private void drawDisplay(DrawContext context) {
        Station station = radio.currentStation();
        if (station == null) {
            context.drawText(
                    textRenderer,
                    Text.translatable("gui.fmradio.no_stations"),
                    displayX + 10,
                    displayY + 10,
                    0xFFFF6B5A,
                    false
            );
            return;
        }

        boolean on = radio.isPowered();
        int primary = on ? 0xFFFFC24A : 0xFF6E6152;
        String frequency = station.frequency() == null || station.frequency().isBlank()
                ? "--.-"
                : station.frequency().trim();

        context.getMatrices().push();
        context.getMatrices().translate(displayX + 10, displayY + 9, 0.0f);
        context.getMatrices().scale(2.4f, 2.4f, 1.0f);
        context.drawText(textRenderer, frequency, 0, 0, primary, false);
        context.getMatrices().pop();

        int frequencyWidth = (int) (textRenderer.getWidth(frequency) * 2.4f);
        String band = station.band() == null ? "" : station.band().trim();
        context.drawText(textRenderer, band, displayX + 14 + frequencyWidth, displayY + 22, primary, false);

        context.drawText(
                textRenderer,
                textRenderer.trimToWidth(station.name(), displayWidth - 20),
                displayX + 10,
                displayY + 38,
                0xFFE8D9C0,
                false
        );
        context.fill(displayX + 8, displayY + 50, displayX + displayWidth - 8, displayY + 51, 0xFF2E3A1D);
        context.drawText(
                textRenderer,
                Text.translatable("gui.fmradio.now_playing"),
                displayX + 10,
                displayY + 55,
                0xFF7A8A5A,
                false
        );

        if (!on) {
            context.drawText(
                    textRenderer,
                    Text.translatable("gui.fmradio.off"),
                    displayX + 10,
                    displayY + 67,
                    0xFF7A6B58,
                    false
            );
        } else if (radio.getState() == RadioManager.State.CONNECTING) {
            drawMarquee(
                    context,
                    Text.translatable("gui.fmradio.connecting").getString(),
                    displayX + 10,
                    displayY + 67,
                    displayWidth - 20,
                    0xFFFFC24A
            );
        } else if (radio.getState() == RadioManager.State.ERROR) {
            String error = Text.translatable("gui.fmradio.error").getString() + ": " + radio.getError();
            context.drawText(
                    textRenderer,
                    textRenderer.trimToWidth(error, displayWidth - 20),
                    displayX + 10,
                    displayY + 67,
                    0xFFFF6B5A,
                    false
            );
        } else if (radio.getNowPlaying().isBlank()) {
            drawMarquee(
                    context,
                    Text.translatable("gui.fmradio.live").getString(),
                    displayX + 10,
                    displayY + 67,
                    displayWidth - 20,
                    0xFF9CFF6B
            );
        } else {
            drawMarquee(
                    context,
                    radio.getNowPlaying(),
                    displayX + 10,
                    displayY + 67,
                    displayWidth - 20,
                    0xFFE8D9C0
            );
        }

        int barsX = displayX + displayWidth - 40;
        int barsY = displayY + 8;
        int bars = switch (radio.getState()) {
            case PLAYING -> 4;
            case CONNECTING -> 2;
            case ERROR -> 1;
            default -> 0;
        };
        for (int i = 0; i < 4; i++) {
            int barHeight = 3 + i * 2;
            int color = i < bars && on ? 0xFFFFB000 : 0xFF3A3A28;
            context.fill(barsX + i * 5, barsY + 9 - barHeight, barsX + i * 5 + 3, barsY + 9, color);
        }

        int ledColor = switch (radio.getState()) {
            case PLAYING -> 0xFF7CFF6B;
            case CONNECTING -> 0xFFFFC24A;
            case ERROR -> 0xFFFF5A4A;
            default -> 0xFF4A3A2E;
        };
        context.fill(displayX + 10, displayY + 79, displayX + 16, displayY + 85, ledColor);
        String status = switch (radio.getState()) {
            case PLAYING -> Text.translatable("gui.fmradio.live").getString();
            case CONNECTING -> Text.translatable("gui.fmradio.connecting").getString();
            case ERROR -> Text.translatable("gui.fmradio.error").getString();
            default -> Text.translatable("gui.fmradio.off").getString();
        };
        context.drawText(textRenderer, status, displayX + 20, displayY + 79, 0xFF7A8A5A, false);
    }

    private void drawMarquee(DrawContext context, String text, int x, int y, int width, int color) {
        if (text == null || text.isEmpty()) {
            return;
        }
        int textWidth = textRenderer.getWidth(text);
        context.enableScissor(x, y - 1, x + width, y + 10);
        if (textWidth <= width) {
            context.drawText(textRenderer, text, x, y, color, false);
        } else {
            int span = textWidth + 30;
            int offset = (int) ((System.currentTimeMillis() / 40L) % span);
            context.drawText(textRenderer, text, x - offset, y, color, false);
            context.drawText(textRenderer, text, x - offset + span, y, color, false);
        }
        context.disableScissor();
    }

    private void drawStationList(DrawContext context, int mouseX, int mouseY) {
        List<Station> stations = radio.getStations();
        int maxScroll = Math.max(0, stations.size() - VISIBLE_ROWS);
        scroll = MathHelper.clamp(scroll, 0, maxScroll);

        if (stations.isEmpty()) {
            context.drawText(
                    textRenderer,
                    Text.translatable("gui.fmradio.no_stations"),
                    listX + 2,
                    listY + 4,
                    0xFFFF6B5A,
                    false
            );
            return;
        }

        int selected = radio.getSelectedIndex();
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int index = scroll + row;
            if (index >= stations.size()) {
                break;
            }
            int rowY = listY + row * ROW_HEIGHT;
            boolean isSelected = index == selected;
            boolean hovered = mouseX >= listX && mouseX < listX + LIST_WIDTH
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;

            int background = isSelected ? 0xFF6E2A1B : (hovered ? 0xFF4A3424 : 0xFF2E2118);
            context.fill(listX, rowY, listX + LIST_WIDTH, rowY + ROW_HEIGHT - 2, background);
            if (isSelected) {
                context.fill(listX, rowY, listX + 3, rowY + ROW_HEIGHT - 2, 0xFFFFB000);
            }

            Station station = stations.get(index);
            String top = station.displayFrequency();
            if (station.genre() != null && !station.genre().isBlank()) {
                top = top.isEmpty() ? station.genre() : top + " · " + station.genre();
            }
            context.drawText(
                    textRenderer,
                    textRenderer.trimToWidth(top, LIST_WIDTH - 10),
                    listX + 6,
                    rowY + 4,
                    isSelected ? 0xFFFFD27A : 0xFFB89A78,
                    false
            );
            context.drawText(
                    textRenderer,
                    textRenderer.trimToWidth(station.name(), LIST_WIDTH - 10),
                    listX + 6,
                    rowY + 13,
                    isSelected ? 0xFFFFFFFF : 0xFFE8D9C0,
                    false
            );
        }

        if (maxScroll > 0) {
            int trackX = listX + LIST_WIDTH + 3;
            int trackHeight = VISIBLE_ROWS * ROW_HEIGHT;
            context.fill(trackX, listY, trackX + 3, listY + trackHeight, 0x44000000);
            int thumbHeight = Math.max(20, trackHeight * VISIBLE_ROWS / stations.size());
            int thumbY = listY + (trackHeight - thumbHeight) * scroll / maxScroll;
            context.fill(trackX, thumbY, trackX + 3, thumbY + thumbHeight, 0xFFFFB000);
        }
    }

    private boolean isOverList(double mouseX, double mouseY) {
        return mouseX >= listX && mouseX < listX + LIST_WIDTH
                && mouseY >= listY && mouseY < listY + VISIBLE_ROWS * ROW_HEIGHT;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isOverList(mouseX, mouseY)) {
            int index = scroll + (int) ((mouseY - listY) / ROW_HEIGHT);
            if (index >= 0 && index < radio.getStations().size()) {
                radio.tune(index);
                ensureSelectedVisible();
                updateButton();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= listX && mouseX < listX + LIST_WIDTH
                && mouseY >= listY && mouseY < listY + VISIBLE_ROWS * ROW_HEIGHT) {
            int maxScroll = Math.max(0, radio.getStations().size() - VISIBLE_ROWS);
            if (maxScroll > 0) {
                scroll = MathHelper.clamp(scroll - (int) Math.signum(verticalAmount), 0, maxScroll);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_8) {
            int index = scroll + (keyCode - GLFW.GLFW_KEY_1);
            if (index >= 0 && index < radio.getStations().size()) {
                radio.tune(index);
                ensureSelectedVisible();
                updateButton();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        radio.saveSettings();
        super.removed();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
