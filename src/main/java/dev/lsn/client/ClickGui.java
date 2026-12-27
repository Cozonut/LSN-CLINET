package dev.lsn.client;

import dev.lsn.client.module.AutoCartRefill;
import dev.lsn.client.module.ReaperMacros;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class ClickGui extends Screen {
    private static final int W = 120, HEADER = 20, ROW = 18, SETTING = 24;
    // Static so panels stay where you left them until the game closes
    private static final int[][] POS = {{10, 40}, {135, 40}, {260, 40}};
    private static final boolean[] COLLAPSED = new boolean[4];
    private static final boolean[] OPEN = new boolean[3];

    private record Panel(String category, String module, BooleanSupplier on, Runnable toggle,
                         String setting, IntSupplier value, IntConsumer set, int min, int max) {}

    // Colours panel
    private static final int[] CPOS = {385, 40};
    private static final String[] CHANNELS = {"R", "G", "B", "A"};
    private static final int[] SHIFTS = {16, 8, 0, 24};
    private static int selected = Theme.ACCENT;
    private boolean draggingColours;
    private int channel = -1;

    private final List<Panel> panels;
    private int dragging = -1, sliding = -1, grabX, grabY;

    public ClickGui(ReaperMacros reaper, AutoCartRefill cart) {
        super(Text.literal("LSN CLIENT"));
        panels = List.of(
                new Panel("Combat", "Reaper Macros", () -> reaper.enabled,
                        () -> reaper.enabled = !reaper.enabled,
                        "Swap back", () -> reaper.swapBackTicks, v -> reaper.swapBackTicks = v, 1, 10),
                new Panel("Utility", "Auto Cart Refill", () -> cart.enabled,
                        () -> cart.enabled = !cart.enabled,
                        "Delay", () -> cart.delayTicks, v -> cart.delayTicks = v, 0, 10),
                new Panel("Visual", "HUD", () -> Theme.hud, () -> Theme.hud = !Theme.hud,
                        null, null, null, 0, 0));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawTextWithShadow(textRenderer, "LSN CLIENT", 20, 14, Theme.get(Theme.ACCENT));
        context.drawTextWithShadow(textRenderer, "Left click: toggle   Right click: settings   Drag headers to move",
                20, height - 16, Theme.get(Theme.DIM));

        renderColours(context, mouseX, mouseY);

        for (int i = 0; i < panels.size(); i++) {
            Panel p = panels.get(i);
            int x = POS[i][0], y = POS[i][1], row = y + HEADER;

            context.fill(x, y, x + W, row, Theme.get(Theme.HEADER));
            header(context, x, y, p.category, COLLAPSED[i]);
            if (COLLAPSED[i]) continue;

            boolean on = p.on.getAsBoolean();
            int fill = on ? Theme.ACCENT : inside(mouseX, mouseY, x, row, ROW) ? Theme.HOVER : Theme.PANEL;
            context.fill(x, row, x + W, row + ROW, Theme.get(fill));
            context.drawTextWithShadow(textRenderer, p.module, x + 6, row + 5, Theme.get(Theme.TEXT));
            if (p.setting != null) {
                context.drawTextWithShadow(textRenderer, OPEN[i] ? "v" : "^", x + W - 12, row + 5, Theme.get(Theme.TEXT));
            }

            if (OPEN[i]) {
                int sy = row + ROW;
                int filled = (p.value.getAsInt() - p.min) * (W - 12) / (p.max - p.min);
                context.fill(x, sy, x + W, sy + SETTING, Theme.get(Theme.PANEL));
                context.drawTextWithShadow(textRenderer, p.setting, x + 6, sy + 4, Theme.get(Theme.TEXT));
                String value = p.value.getAsInt() + "t";
                context.drawTextWithShadow(textRenderer, value, x + W - 6 - textRenderer.getWidth(value), sy + 4, Theme.get(Theme.DIM));
                context.fill(x + 6, sy + 17, x + W - 6, sy + 19, Theme.get(Theme.TRACK));
                context.fill(x + 6, sy + 17, x + 6 + filled, sy + 19, Theme.get(Theme.ACCENT));
                context.fill(x + 4 + filled, sy + 15, x + 8 + filled, sy + 21, Theme.get(Theme.TEXT));
            }
        }
    }

    private void renderColours(DrawContext context, int mouseX, int mouseY) {
        int x = CPOS[0], y = CPOS[1];
        context.fill(x, y, x + W, y + HEADER, Theme.get(Theme.HEADER));
        header(context, x, y, "Colours", COLLAPSED[3]);
        if (COLLAPSED[3]) return;

        // One row per colour, then Reset
        for (int i = 0; i <= Theme.NAMES.length; i++) {
            int row = y + HEADER + i * 14;
            boolean reset = i == Theme.NAMES.length;
            context.fill(x, row, x + W, row + 14,
                    Theme.get(inside(mouseX, mouseY, x, row, 14) ? Theme.HOVER : Theme.PANEL));
            context.drawTextWithShadow(textRenderer, reset ? "Reset all" : Theme.NAMES[i], x + 6, row + 3,
                    Theme.get(i == selected ? Theme.TEXT : Theme.DIM));
            if (!reset) context.fill(x + W - 16, row + 2, x + W - 6, row + 12, Theme.get(i));
        }

        // Red, green, blue and alpha sliders for the selected colour
        for (int c = 0; c < 4; c++) {
            int row = sliderTop() + c * 14;
            int filled = ((Theme.get(selected) >>> SHIFTS[c]) & 255) * (W - 24) / 255;
            context.fill(x, row, x + W, row + 14, Theme.get(Theme.PANEL));
            context.drawTextWithShadow(textRenderer, CHANNELS[c], x + 6, row + 3, Theme.get(Theme.TEXT));
            context.fill(x + 18, row + 6, x + W - 6, row + 8, Theme.get(Theme.TRACK));
            context.fill(x + 18, row + 6, x + 18 + filled, row + 8, Theme.get(Theme.ACCENT));
            context.fill(x + 16 + filled, row + 4, x + 20 + filled, row + 10, Theme.get(Theme.TEXT));
        }
    }

    private void header(DrawContext context, int x, int y, String title, boolean collapsed) {
        context.drawTextWithShadow(textRenderer, title, x + 6, y + 6, Theme.get(Theme.TEXT));
        context.drawTextWithShadow(textRenderer, collapsed ? "^" : "v", x + W - 12, y + 6, Theme.get(Theme.TEXT));
    }

    private int sliderTop() {
        return CPOS[1] + HEADER + (Theme.NAMES.length + 1) * 14;
    }

    private void slideColour(double mouseX) {
        double part = Math.max(0, Math.min(1, (mouseX - CPOS[0] - 18) / (W - 24)));
        int value = (int) Math.round(part * 255);
        // Keep alpha from going fully invisible
        if (channel == 3) value = Math.max(40, value);
        int shift = SHIFTS[channel];
        Theme.set(selected, (Theme.get(selected) & ~(255 << shift)) | (value << shift));
    }

    private static boolean inside(double mx, double my, int x, int y, int h) {
        return mx >= x && mx < x + W && my >= y && my < y + h;
    }

    private void slide(int i, double mouseX) {
        Panel p = panels.get(i);
        double part = Math.max(0, Math.min(1, (mouseX - POS[i][0] - 6) / (W - 12)));
        p.set.accept(p.min + (int) Math.round(part * (p.max - p.min)));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == 0) {
            if (inside(mx, my, CPOS[0], CPOS[1], HEADER) && mx >= CPOS[0] + W - 18) {
                COLLAPSED[3] = !COLLAPSED[3];
                return true;
            }
            if (inside(mx, my, CPOS[0], CPOS[1], HEADER)) {
                draggingColours = true;
                grabX = (int) mx - CPOS[0];
                grabY = (int) my - CPOS[1];
                return true;
            }
            for (int i = 0; !COLLAPSED[3] && i <= Theme.NAMES.length; i++) {
                if (inside(mx, my, CPOS[0], CPOS[1] + HEADER + i * 14, 14)) {
                    if (i == Theme.NAMES.length) Theme.reset();
                    else selected = i;
                    return true;
                }
            }
            for (int c = 0; !COLLAPSED[3] && c < 4; c++) {
                if (inside(mx, my, CPOS[0], sliderTop() + c * 14, 14)) {
                    channel = c;
                    slideColour(mx);
                    return true;
                }
            }
        }
        for (int i = panels.size() - 1; i >= 0; i--) {
            int x = POS[i][0], y = POS[i][1], row = y + HEADER;
            if (inside(mx, my, x, y, HEADER) && click.button() == 0 && mx >= x + W - 18) {
                COLLAPSED[i] = !COLLAPSED[i];
                return true;
            }
            if (inside(mx, my, x, y, HEADER) && click.button() == 0) {
                dragging = i;
                grabX = (int) mx - x;
                grabY = (int) my - y;
                return true;
            }
            if (COLLAPSED[i]) continue;
            if (inside(mx, my, x, row, ROW)) {
                if (click.button() == 0 && mx >= x + W - 18 && panels.get(i).setting != null) {
                    OPEN[i] = !OPEN[i];
                    return true;
                }
                if (click.button() == 0) panels.get(i).toggle.run();
                if (click.button() == 1 && panels.get(i).setting != null) OPEN[i] = !OPEN[i];
                return true;
            }
            if (OPEN[i] && inside(mx, my, x, row + ROW, SETTING) && click.button() == 0) {
                sliding = i;
                slide(i, mx);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (draggingColours) {
            CPOS[0] = (int) click.x() - grabX;
            CPOS[1] = (int) click.y() - grabY;
            return true;
        }
        if (channel >= 0) {
            slideColour(click.x());
            return true;
        }
        if (dragging >= 0) {
            POS[dragging][0] = (int) click.x() - grabX;
            POS[dragging][1] = (int) click.y() - grabY;
            return true;
        }
        if (sliding >= 0) {
            slide(sliding, click.x());
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = -1;
        sliding = -1;
        channel = -1;
        draggingColours = false;
        return super.mouseReleased(click);
    }

    @Override
    public void removed() {
        Theme.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
