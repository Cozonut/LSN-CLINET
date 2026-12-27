package dev.lsn.client;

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
        for (int i = -1; i < lines.size(); i++) {
            boolean on = i >= 0 && lines.get(i).on().getAsBoolean();
            if (i >= 0) {
                slide[i] += ((Theme.hud ? 1 : 0) - slide[i]) * step * Math.max(0.3f, 1 - i * 0.07f);
                glow[i] += ((on ? 1 : 0) - glow[i]) * step;
            }
            float shown = i < 0 ? slide[0] : slide[i];
            if (shown < 0.02f) continue;

            String text = i < 0 ? "LSN CLIENT" : lines.get(i).name().get() + (on ? "  ON" : "  OFF");
            int x = Math.round(-160 * (1 - shown)) + 5;
            int y = 5 + (i + 1) * 15;
            float lit = i < 0 ? 1 : glow[i];
            Draw.glow(context, x, y, Draw.width(text) + 12, 13, 6, Theme.get(Theme.ACCENT), lit * shown);
            Draw.round(context, x, y, Draw.width(text) + 12, 13, 6, Theme.get(Theme.PANEL));
            Draw.text(context, text, x + 6, y + 3,
                    i < 0 ? Theme.get(Theme.TEXT) : Draw.blend(Theme.get(Theme.DIM), Theme.get(Theme.ACCENT), lit));
        }
    }
}
