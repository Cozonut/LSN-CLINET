package dev.lsn.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** On-screen module list: lines slide in and colours fade when toggled. */
public class Hud {
    public record Line(Supplier<String> name, BooleanSupplier on) {}

    private final List<Line> lines;
    private final float[] slide, glow;
    private long last = System.nanoTime();

    public Hud(List<Line> lines) {
        this.lines = lines;
        slide = new float[lines.size()];
        glow = new float[lines.size()];
    }

    public void render(DrawContext context) {
        long now = System.nanoTime();
        float seconds = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        float step = 1 - (float) Math.exp(-10 * seconds);   // same speed at any FPS
        var font = MinecraftClient.getInstance().textRenderer;

        for (int i = -1; i < lines.size(); i++) {
            boolean on = i >= 0 && lines.get(i).on().getAsBoolean();
            if (i >= 0) {
                // Each line is slightly slower than the one above
                slide[i] += ((Theme.hud ? 1 : 0) - slide[i]) * step * (1 - i * 0.1f);
                glow[i] += ((on ? 1 : 0) - glow[i]) * step;
            }
            float shown = i < 0 ? slide[0] : slide[i];
            if (shown < 0.02f) continue;

            String text = i < 0 ? "LSN CLIENT" : lines.get(i).name().get() + (on ? "  ON" : "  OFF");
            int x = Math.round(-130 * (1 - shown)) + 4;
            int y = 4 + (i + 1) * 12;
            if (i < 0) {
                context.drawTextWithShadow(font, text, x, y, Theme.get(Theme.TEXT));
                continue;
            }
            int bar = Math.round(10 * glow[i]);
            context.fill(x, y + 4 - bar / 2, x + 2, y + 4 + bar / 2, Theme.get(Theme.ACCENT));
            context.drawTextWithShadow(font, text, x + Math.round(5 * glow[i]), y,
                    blend(Theme.get(Theme.DIM), Theme.get(Theme.ACCENT), glow[i]));
        }
    }

    private static int blend(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int from = (a >>> shift) & 255, to = (b >>> shift) & 255;
            result |= Math.round(from + (to - from) * t) << shift;
        }
        return result;
    }
}
