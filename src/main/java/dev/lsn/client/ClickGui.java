package dev.lsn.client;

import dev.lsn.client.module.*;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.*;

public class ClickGui extends Screen {
    private static final int W = 120, HEADER = 20, ROW = 18, SETTING = 24, COLOUR_ROW = 14;

    // Static so the layout is remembered until the game closes
    private static final int[][] POS = {{10, 40}, {135, 40}, {260, 40}, {385, 40}};
    private static final boolean[] COLLAPSED = new boolean[4];
    private static final List<String> OPEN = new ArrayList<>();
    private static int selected = Theme.ACCENT;

    private record Slider(String name, IntSupplier get, IntConsumer set, int min, int max, String unit) {
        Slider(String name, IntSupplier get, IntConsumer set, int min, int max) {
            this(name, get, set, min, max, "t");
        }
    }
    private record Module(String name, BooleanSupplier on, Runnable toggle, List<Slider> sliders, int bind) {}
    private record Category(String name, List<Module> modules) {}
    /** One clickable row, rebuilt every frame so clicks always match what is drawn. */
    private record Hit(int x, int y, int h, IntConsumer click, Consumer<Double> drag) {}

    private final List<Category> categories;
    private final List<Hit> hits = new ArrayList<>();
    private Consumer<Double> sliding;
    private int dragging = -1, grabX, grabY;
    private int binding = -1;   // module waiting for a key

    public ClickGui(ReaperMacros reaper, SpearSwap spear, AutoCartRefill cart, LeverBind lever, AutoInvTotem totem) {
        super(Text.literal("LSN CLIENT"));
        categories = List.of(
                new Category("Combat", List.of(
                        new Module("Reaper Macros", () -> reaper.enabled, () -> reaper.enabled = !reaper.enabled,
                                List.of(new Slider("Swap back", () -> reaper.swapBackTicks, v -> reaper.swapBackTicks = v, 1, 10)), Theme.REAPER),
                        new Module("Spear Swap", () -> spear.enabled, () -> spear.enabled = !spear.enabled,
                                List.of(new Slider("Repeat", () -> spear.repeatTicks, v -> spear.repeatTicks = v, 5, 40),
                                        new Slider("Swap back", () -> spear.swapBackTicks, v -> spear.swapBackTicks = v, 1, 10)), Theme.SPEAR),
                        new Module("Auto Inv Totem", () -> totem.enabled, () -> totem.enabled = !totem.enabled,
                                List.of(new Slider("Delay", () -> totem.delayTicks, v -> totem.delayTicks = v, 0, 20),
                                        new Slider("Hotbar slot", () -> totem.hotbarSlot, v -> totem.hotbarSlot = v, 0, 9, ""),
                                        new Slider("Auto open", () -> totem.autoOpen, v -> totem.autoOpen = v, 0, 1, ""),
                                        new Slider("Close delay", () -> totem.closeTicks, v -> totem.closeTicks = v, 0, 20)), Theme.TOTEM))),
                new Category("Utility", List.of(
                        new Module("Auto Cart Refill", () -> cart.enabled, () -> cart.enabled = !cart.enabled,
                                List.of(new Slider("Delay", () -> cart.delayTicks, v -> cart.delayTicks = v, 0, 10)), Theme.CART),
                        new Module("LeverBind", () -> lever.enabled, () -> lever.enabled = !lever.enabled,
                                List.of(new Slider("Hotbar slot", () -> Theme.leverSlot, v -> Theme.leverSlot = v, 1, 9, ""),
                                        new Slider("Delay", () -> lever.delayTicks, v -> lever.delayTicks = v, 0, 20)), Theme.LEVER))),
                new Category("Visual", List.of(
                        new Module("Pearl ESP", () -> PearlEsp.enabled, () -> PearlEsp.enabled = !PearlEsp.enabled, List.of(), Theme.PEARL),
                        new Module("Turtle ESP", () -> TurtleEsp.enabled, () -> TurtleEsp.enabled = !TurtleEsp.enabled, List.of(), Theme.TURTLE_ESP),
                        new Module("Trap ESP", () -> TrapEsp.enabled, () -> TrapEsp.enabled = !TrapEsp.enabled,
                                List.of(new Slider("Chunk range", () -> TrapEsp.chunkRange, v -> TrapEsp.chunkRange = v, 1, 8, "")), Theme.TRAP_ESP),
                        new Module("HUD", () -> Theme.hud, () -> Theme.hud = !Theme.hud, List.of(), Theme.HUD))));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        hits.clear();
        context.drawTextWithShadow(textRenderer, "Left click: toggle   Right click: settings", 10, height - 14, Theme.get(Theme.DIM));

        for (int c = 0; c < 4; c++) {
            int id = c, x = POS[c][0], y = POS[c][1];
            row(context, mouseX, mouseY, x, y, HEADER, Theme.HEADER,
                    c < 3 ? categories.get(c).name() : "Colours", COLLAPSED[c] ? "^" : "v");
            hits.add(new Hit(x, y, HEADER, button -> {
                if (button == 1) {
                    COLLAPSED[id] = !COLLAPSED[id];
                } else {
                    dragging = id;
                }
            }, null));
            if (COLLAPSED[c]) continue;
            y += HEADER;

            if (c == 3) {
                colours(context, mouseX, mouseY, x, y);
                continue;
            }
            for (Module m : categories.get(c).modules()) {
                boolean open = OPEN.contains(m.name());
                row(context, mouseX, mouseY, x, y, ROW, m.on().getAsBoolean() ? Theme.ACCENT : Theme.PANEL,
                        m.name(), open ? "v" : "^");
                hits.add(new Hit(x, y, ROW, button -> {
                    if (button == 0) m.toggle().run();
                    else if (!OPEN.remove(m.name())) OPEN.add(m.name());
                }, null));
                y += ROW;
                if (!open) continue;

                for (Slider s : m.sliders()) {
                    slider(context, x, y, SETTING, s.name(), s.get().getAsInt() + s.unit(),
                            (s.get().getAsInt() - s.min()) / (double) (s.max() - s.min()),
                            part -> s.set().accept(s.min() + (int) Math.round(part * (s.max() - s.min()))));
                    y += SETTING;
                }
                String key = binding == m.bind() ? "press..." : Theme.keyName(m.bind());
                row(context, mouseX, mouseY, x, y, ROW, Theme.PANEL, "Key: " + key, "");
                hits.add(new Hit(x, y, ROW, button -> binding = m.bind(), null));
                y += ROW;
            }
        }
    }

    private void colours(DrawContext context, int mx, int my, int x, int y) {
        for (int i = 0; i <= Theme.NAMES.length; i++) {
            int id = i;
            boolean reset = i == Theme.NAMES.length;
            row(context, mx, my, x, y, COLOUR_ROW, Theme.PANEL, reset ? "Reset all" : Theme.NAMES[i], "");
            if (!reset) context.fill(x + W - 16, y + 2, x + W - 6, y + 12, Theme.get(i));
            hits.add(new Hit(x, y, COLOUR_ROW, button -> {
                if (reset) Theme.reset();
                else selected = id;
            }, null));
            y += COLOUR_ROW;
        }
        String[] names = {"R", "G", "B", "A"};
        int[] shifts = {16, 8, 0, 24};
        for (int c = 0; c < 4; c++) {
            int shift = shifts[c], min = c == 3 ? 40 : 0;
            int value = (Theme.get(selected) >>> shift) & 255;
            slider(context, x, y, COLOUR_ROW + 6, names[c] + " " + Theme.NAMES[selected], "" + value, value / 255.0, part -> {
                int v = Math.max(min, (int) Math.round(part * 255));
                Theme.set(selected, (Theme.get(selected) & ~(255 << shift)) | (v << shift));
            });
            y += COLOUR_ROW + 6;
        }
    }

    private void row(DrawContext context, int mx, int my, int x, int y, int h, int fill, String text, String mark) {
        if (fill == Theme.PANEL && inside(mx, my, x, y, h)) fill = Theme.HOVER;
        context.fill(x, y, x + W, y + h, Theme.get(fill));
        context.drawTextWithShadow(textRenderer, text, x + 6, y + (h - 8) / 2, Theme.get(Theme.TEXT));
        context.drawTextWithShadow(textRenderer, mark, x + W - 12, y + (h - 8) / 2, Theme.get(Theme.TEXT));
    }

    private void slider(DrawContext context, int x, int y, int h, String name, String value, double part, Consumer<Double> set) {
        int filled = (int) (part * (W - 12));
        context.fill(x, y, x + W, y + h, Theme.get(Theme.PANEL));
        context.drawTextWithShadow(textRenderer, name, x + 6, y + 3, Theme.get(Theme.TEXT));
        context.drawTextWithShadow(textRenderer, value, x + W - 6 - textRenderer.getWidth(value), y + 3, Theme.get(Theme.DIM));
        context.fill(x + 6, y + h - 5, x + W - 6, y + h - 3, Theme.get(Theme.TRACK));
        context.fill(x + 6, y + h - 5, x + 6 + filled, y + h - 3, Theme.get(Theme.ACCENT));
        context.fill(x + 4 + filled, y + h - 7, x + 8 + filled, y + h - 1, Theme.get(Theme.TEXT));
        hits.add(new Hit(x, y, h, null, mouseX -> set.accept(Math.max(0, Math.min(1, (mouseX - x - 6) / (W - 12))))));
    }

    private static boolean inside(double mx, double my, int x, int y, int h) {
        return mx >= x && mx < x + W && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (!inside(mx, my, hit.x(), hit.y(), hit.h())) continue;
            grabX = (int) mx - hit.x();
            grabY = (int) my - hit.y();
            if (hit.drag() != null) {
                sliding = hit.drag();
                sliding.accept(mx);
            } else {
                hit.click().accept(click.button());
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging >= 0) {
            POS[dragging][0] = (int) click.x() - grabX;
            POS[dragging][1] = (int) click.y() - grabY;
        } else if (sliding != null) {
            sliding.accept(click.x());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = -1;
        sliding = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (binding < 0) return super.keyPressed(input);
        int key = input.key();
        // 256 Esc cancels, 259/261 Backspace/Delete unbind, 344 Right Shift opens this menu
        if (key == 259 || key == 261) Theme.BINDS[binding] = -1;
        else if (key != 256 && key != 344) Theme.BINDS[binding] = key;
        binding = -1;
        return true;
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
