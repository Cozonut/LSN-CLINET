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
    private boolean[] before;

    public Hud(List<Line> lines) {
        this.lines = lines;
        slide = new float[lines.size()];
        glow = new float[lines.size()];
    }

    // A sound whenever a module turns on or off, however it was done
    private void sounds() {
        boolean first = before == null;
        if (first) before = new boolean[lines.size()];
        for (int i = 0; i < lines.size(); i++) {
            boolean on = lines.get(i).on().getAsBoolean();
            if (!first && on != before[i]) dev.lsn.client.module.Sounds.chime(on ? 1.6f : 0.9f);
            before[i] = on;
        }
    }

    public void render(DrawContext context) {
        sounds();
        long now = System.nanoTime();
        float seconds = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        float step = 1 - (float) Math.exp(-10 * seconds);   // same speed at any FPS
        float row = 0;
        for (int i = -1; i < lines.size(); i++) {
            boolean on = i >= 0 && lines.get(i).on().getAsBoolean();
            if (i >= 0) {
                slide[i] += ((Theme.hud && on ? 1 : 0) - slide[i]) * step;
                glow[i] = on ? 1 : slide[i];
            }
            float shown = i < 0 ? (Theme.hud ? 1 : 0) : slide[i];
            if (shown < 0.02f) continue;

            String text = i < 0 ? "LSN CLIENT" : lines.get(i).name().get() + "";
            int x = Math.round(-160 * (1 - shown)) + 5;
            int y = 4 + Math.round(row * 13);
            row += i < 0 ? 1 : shown;
            float lit = i < 0 ? 1 : glow[i];
            if (i < 0) {   // status bar: client, ping and name
                var mc = net.minecraft.client.MinecraftClient.getInstance();
                var entry = mc.player == null || mc.getNetworkHandler() == null ? null
                        : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                text = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                        + "  •  LSN Client  •  " + (entry == null ? 0 : entry.getLatency()) + "ms  •  "
                        + mc.getSession().getUsername();
            }
            Draw.bubble(context, x, y, Draw.width(text) + 12, 12, 6, Theme.get(Theme.PANEL));
            Draw.text(context, text, x + 6, y + 3,
                    i < 0 ? Theme.get(Theme.TEXT) : Draw.blend(Theme.get(Theme.DIM), Theme.get(Theme.ACCENT), lit));
        }
    }
}
