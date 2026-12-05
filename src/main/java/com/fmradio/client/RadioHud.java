package com.fmradio.client;

import com.fmradio.client.gui.RadioScreen;
import com.fmradio.config.Station;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/**
 * Small "now playing" card in the top-left corner while the radio is on.
 * Hidden while the tuning screen is open.
 */
public final class RadioHud {
    private RadioHud() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register((context, tickCounter) -> render(context));
    }

    private static void render(DrawContext context) {
        RadioManager radio = RadioManager.get();
        if (!radio.isPowered()) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen instanceof RadioScreen || client.options.hudHidden) {
            return;
        }

        Station station = radio.currentStation();
        if (station == null) {
            return;
        }

        int x = 6;
        int y = 6;
        int width = 204;
        int height = 38;

        context.fill(x + 2, y + 2, x + width + 2, y + height + 2, 0x55000000);
        context.fill(x, y, x + width, y + height, 0xC0140F0A);
        context.drawBorder(x, y, width, height, 0xFF6B4A2F);
        context.fill(x, y, x + 3, y + height, 0xFFFFB000);

        String frequency = station.displayFrequency();
        String firstLine = frequency.isEmpty() ? station.name() : frequency + "  " + station.name();
        context.drawText(
                client.textRenderer,
                client.textRenderer.trimToWidth(firstLine, width - 12),
                x + 7,
                y + 5,
                0xFFFFC24A,
                true
        );

        String secondLine = switch (radio.getState()) {
            case CONNECTING -> Text.translatable("hud.fmradio.connecting").getString();
            case ERROR -> Text.translatable("hud.fmradio.error").getString();
            case PLAYING -> radio.getNowPlaying().isBlank()
                    ? Text.translatable("hud.fmradio.live").getString()
                    : radio.getNowPlaying();
            default -> "";
        };
        if (!secondLine.isEmpty()) {
            context.drawText(
                    client.textRenderer,
                    client.textRenderer.trimToWidth(secondLine, width - 12),
                    x + 7,
                    y + 20,
                    0xFFE8D9C0,
                    true
            );
        }
    }
}
