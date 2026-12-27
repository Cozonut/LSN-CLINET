package dev.lsn.client;

import dev.lsn.client.module.*;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.*;
import java.util.function.*;

public class ClickGui extends Screen {
    private static final int W = 420, H = 240, SIDE = 100;

    // Static so the window remembers where you left it
    private static int offsetX, offsetY, page;
    private static int selected = Theme.ACCENT;

    private record Slider(String name, IntSupplier get, IntConsumer set, int min, int max, String unit) {
        Slider(String name, IntSupplier get, IntConsumer set, int min, int max) {
            this(name, get, set, min, max, "t");
        }
    }
    private record Module(String name, String info, BooleanSupplier on, Runnable toggle, List<Slider> sliders, int bind) {}
    private record Category(String name, List<Module> modules) {}
    /** A clickable area, rebuilt every frame so clicks match what is drawn. */
    private record Hit(int x, int y, int w, int h, IntConsumer click, Consumer<Double> drag) {}

    private final List<Category> categories;
    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Float> fade = new HashMap<>(), hover = new HashMap<>();
    private Module settings;
    private Consumer<Double> sliding;
    private boolean moving;
    private int grabX, grabY, binding = -1;
    private float step, open;
    private long last = System.nanoTime();

    public ClickGui(ReaperMacros reaper, SpearSwap spear, AutoCartRefill cart, LeverBind lever, AutoInvTotem totem) {
        super(Text.literal("LSN CLIENT"));
        categories = List.of(
                new Category("Combat", List.of(
                        new Module("Reaper Macros", "Swap to axe on hit", () -> reaper.enabled, () -> reaper.enabled = !reaper.enabled,
                                List.of(new Slider("Swap back", () -> reaper.swapBackTicks, v -> reaper.swapBackTicks = v, 1, 10)), Theme.REAPER),
                        new Module("Spear Swap", "Lunge with a key", () -> spear.enabled, () -> spear.enabled = !spear.enabled,
                                List.of(new Slider("Repeat", () -> spear.repeatTicks, v -> spear.repeatTicks = v, 5, 40),
                                        new Slider("Swap back", () -> spear.swapBackTicks, v -> spear.swapBackTicks = v, 1, 10)), Theme.SPEAR),
                        new Module("Cannon Breaker", "Hold to auto click", () -> CannonBreaker.enabled, () -> CannonBreaker.enabled = !CannonBreaker.enabled,
                                List.of(new Slider("Min CPS", () -> CannonBreaker.minCps, v -> CannonBreaker.minCps = v, 1, 30, ""),
                                        new Slider("Max CPS", () -> CannonBreaker.maxCps, v -> CannonBreaker.maxCps = v, 1, 30, "")), Theme.CANNON),
                        new Module("No Friend Damage", "Spares friends", () -> Friends.noDamage, () -> Friends.noDamage = !Friends.noDamage, List.of(), Theme.NOFRIEND),
                        new Module("Aim Optimiser", "Slower aim in water", () -> AimOptimiser.enabled, () -> AimOptimiser.enabled = !AimOptimiser.enabled,
                                List.of(new Slider("Slow by", () -> AimOptimiser.slow, v -> AimOptimiser.slow = v, 5, 90, "%"),
                                        new Slider("Within", () -> AimOptimiser.range, v -> AimOptimiser.range = v, 2, 20, "m")), Theme.AIM),
                        new Module("Chain Counter", "Counts sword hits", () -> ChainCounter.enabled, () -> ChainCounter.enabled = !ChainCounter.enabled,
                                List.of(new Slider("Size", () -> ChainCounter.size, v -> ChainCounter.size = v, 1, 5, "")), Theme.CHAIN_HUD),
                        new Module("Auto Inv Totem", "Refills your totems", () -> totem.enabled, () -> totem.enabled = !totem.enabled,
                                List.of(new Slider("Delay", () -> totem.delayTicks, v -> totem.delayTicks = v, 0, 20),
                                        new Slider("Hotbar slot", () -> totem.hotbarSlot, v -> totem.hotbarSlot = v, 0, 9, ""),
                                        new Slider("Auto open", () -> totem.autoOpen, v -> totem.autoOpen = v, 0, 1, ""),
                                        new Slider("Close delay", () -> totem.closeTicks, v -> totem.closeTicks = v, 0, 20)), Theme.TOTEM))),
                new Category("Utility", List.of(
                        new Module("Auto Cart Refill", "Restocks TNT carts", () -> cart.enabled, () -> cart.enabled = !cart.enabled,
                                List.of(new Slider("Delay", () -> cart.delayTicks, v -> cart.delayTicks = v, 0, 10)), Theme.CART),
                        new Module("Shard Info", "Join and leave alerts", () -> ShardInfo.enabled, () -> ShardInfo.enabled = !ShardInfo.enabled,
                                List.of(new Slider("Your area", () -> ShardInfo.area, v -> ShardInfo.area = v, 0, 1, ""),
                                        new Slider("Server list", () -> ShardInfo.serverList, v -> ShardInfo.serverList = v, 0, 1, "")), Theme.SHARD_INFO),
                        new Module("Freecam", "Fly the camera", () -> Freecam.enabled, () -> Freecam.enabled = !Freecam.enabled,
                                List.of(new Slider("Speed", () -> Freecam.speed, v -> Freecam.speed = v, 4, 40, "")), Theme.FREECAM),
                        new Module("Anti Drop", "Keeps valuables", () -> AntiDrop.enabled, () -> AntiDrop.enabled = !AntiDrop.enabled, List.of(), Theme.ANTIDROP),
                        new Module("LeverBind", "Levers to hotbar", () -> lever.enabled, () -> lever.enabled = !lever.enabled,
                                List.of(new Slider("Hotbar slot", () -> Theme.leverSlot, v -> Theme.leverSlot = v, 1, 9, ""),
                                        new Slider("Delay", () -> lever.delayTicks, v -> lever.delayTicks = v, 0, 20)), Theme.LEVER))),
                new Category("Visual", List.of(
                        new Module("Pearl ESP", "Outlines pearls", () -> PearlEsp.enabled, () -> PearlEsp.enabled = !PearlEsp.enabled, List.of(), Theme.PEARL),
                        new Module("Turtle ESP", "Marks Turtle Master", () -> TurtleEsp.enabled, () -> TurtleEsp.enabled = !TurtleEsp.enabled, List.of(), Theme.TURTLE_ESP),
                        new Module("Trap ESP", "Shows trap items", () -> TrapEsp.enabled, () -> TrapEsp.enabled = !TrapEsp.enabled,
                                List.of(new Slider("Chunk range", () -> TrapEsp.chunkRange, v -> TrapEsp.chunkRange = v, 1, 8, "")), Theme.TRAP_ESP),
                        new Module("Nametags", "Gear and health", () -> Nametags.enabled, () -> Nametags.enabled = !Nametags.enabled,
                                List.of(new Slider("Range", () -> Nametags.range, v -> Nametags.range = v, 16, 128, "m"),
                                        new Slider("Name bar size", () -> Nametags.tagSize, v -> Nametags.tagSize = v, 50, 200, "%"),
                                        new Slider("Item size", () -> Nametags.itemSize, v -> Nametags.itemSize = v, 50, 200, "%"),
                                        new Slider("Durability size", () -> Nametags.numberSize, v -> Nametags.numberSize = v, 50, 200, "%")), Theme.NAMETAGS),
                        new Module("Name Protect", "Hides real names", () -> NameProtect.enabled, () -> NameProtect.enabled = !NameProtect.enabled, List.of(), Theme.NAME_PROTECT),
                        new Module("Cape", "LSN cape", () -> Cape.enabled, () -> Cape.enabled = !Cape.enabled, List.of(), Theme.CAPE),
                        new Module("Scoreboard", "Custom sidebar", () -> Scoreboard.enabled, () -> Scoreboard.enabled = !Scoreboard.enabled,
                                List.of(new Slider("Lobby layout", () -> Scoreboard.lobby, v -> Scoreboard.lobby = v, 0, 1, "")), Theme.SCORE),
                        new Module("HUD", "On-screen list", () -> Theme.hud, () -> Theme.hud = !Theme.hud, List.of(), Theme.HUD))),
                new Category("Widgets", List.of(
                        new Module("FPS", "Frame rate", () -> Widgets.enabled[0], () -> Widgets.enabled[0] = !Widgets.enabled[0], List.of(), Theme.FPS),
                        new Module("Spotify", "Current song", () -> Widgets.enabled[1], () -> Widgets.enabled[1] = !Widgets.enabled[1], List.of(), Theme.SPOTIFY),
                        new Module("Direction", "N, NE, E...", () -> Widgets.enabled[2], () -> Widgets.enabled[2] = !Widgets.enabled[2], List.of(), Theme.DIRECTION))),
                new Category("Team", List.of(
                        new Module("Ping", "Mark a spot", () -> Team.ping, () -> Team.ping = !Team.ping,
                                List.of(new Slider("Stays for", () -> Team.pingSeconds, v -> Team.pingSeconds = v, 3, 60, "s")), Theme.PING),
                        new Module("Team Tracker", "Teammate faces", () -> Team.tracker, () -> Team.tracker = !Team.tracker,
                                List.of(new Slider("Show beyond", () -> Team.trackFrom, v -> Team.trackFrom = v, 20, 500, "m")), Theme.TRACKER))));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        hits.clear();
        long now = System.nanoTime();
        step = 1 - (float) Math.exp(-14 * Math.min(0.1f, (now - last) / 1e9f));
        last = now;
        open += (1 - open) * step;

        // The window eases up into place when opened
        int x = (width - W) / 2 + offsetX, y = (height - H) / 2 + offsetY + Math.round((1 - open) * 14);
        int accent = Theme.get(Theme.ACCENT), text = Theme.get(Theme.TEXT), dim = Theme.get(Theme.DIM);

        Draw.glow(context, x, y, W, H, 12, accent, 1);
        Draw.round(context, x, y, W, H, 12, Theme.get(Theme.PANEL));

        Draw.text(context, "LSN CLIENT", x + 14, y + 16, text);
        hits.add(new Hit(x, y, SIDE, 34, button -> moving = true, null));
        for (int i = 0; i <= categories.size() + 1; i++) {
            int id = i, ty = y + 42 + i * 26;
            String name = i < categories.size() ? categories.get(i).name() : i == categories.size() ? "Colours" : "Friends";
            float on = ease(fade, "tab" + i, page == i);
            float over = ease(hover, "tab" + i, inside(mouseX, mouseY, x + 8, ty, SIDE - 14, 22));
            Draw.glow(context, x + 8, ty, SIDE - 14, 22, 7, accent, on);
            Draw.round(context, x + 8, ty, SIDE - 14, 22, 7,
                    Draw.blend(Draw.alpha(Theme.get(Theme.HOVER), over), accent, on));
            Draw.text(context, name, x + 18, ty + 7, Draw.blend(dim, text, Math.max(on, over)));
            hits.add(new Hit(x + 8, ty, SIDE - 14, 22, button -> {
                if (id > categories.size()) {
                    client.setScreen(new FieldsScreen(this, true));
                    return;
                }
                page = id;
                settings = null;
                binding = -1;
            }, null));
        }

        int cx = x + SIDE + 6, cw = W - SIDE - 16;
        Draw.round(context, cx, y + 10, cw, 26, 8, Theme.get(Theme.HEADER));
        String title = settings != null ? settings.name() : page < categories.size() ? categories.get(page).name() : "Colours";
        String info = settings != null ? settings.info() : "";

        if (page == categories.size()) {
            colours(context, cx, y + 44, cw);
        } else if (settings != null) {
            settingsPage(context, mouseX, mouseY, cx, y + 44, cw);
            Draw.text(context, "Back", cx + cw - 30, y + 19, accent);
            hits.add(new Hit(cx + cw - 40, y + 10, 40, 26, button -> {
                settings = null;
                binding = -1;
            }, null));
        } else {
            List<Module> modules = categories.get(page).modules();
            int card = (cw - 8) / 2;
            for (int i = 0; i < modules.size(); i++) {
                Module m = modules.get(i);
                int mx = cx + (i % 2) * (card + 8), my = y + 44 + (i / 2) * 46;
                boolean over = inside(mouseX, mouseY, mx, my, card, 40);
                if (over) info = m.info() + "  (right click: settings)";
                float on = ease(fade, m.name(), m.on().getAsBoolean());
                float lift = ease(hover, m.name(), over);
                Draw.glow(context, mx, my, card, 40, 9, accent, on);
                int base = Draw.blend(Theme.get(Theme.HEADER), Theme.get(Theme.HOVER), lift);
                Draw.round(context, mx, my, card, 40, 9, Draw.blend(base, accent, on));
                Draw.text(context, m.name(), mx + 10, my + 9, text);
                Draw.text(context, m.info(), mx + 10, my + 24, Draw.blend(dim, text, on));
                hits.add(new Hit(mx, my, card, 40, button -> {
                    if (button == 0) m.toggle().run();
                    else if (button == 1) settings = m;
                }, null));
            }
        }
        Draw.text(context, title, cx + 10, y + 19, text);
        if (!info.isEmpty() && settings == null) Draw.text(context, info, cx + 20 + Draw.width(title), y + 19, dim);
    }

    private float ease(Map<String, Float> map, String key, boolean target) {
        float value = map.getOrDefault(key, 0f);
        value += ((target ? 1 : 0) - value) * step;
        map.put(key, value);
        return value;
    }

    private void settingsPage(DrawContext context, int mouseX, int mouseY, int x, int y, int w) {
        for (Slider s : settings.sliders()) {
            slider(context, x, y, w, s.name(), s.get().getAsInt() + s.unit(),
                    (s.get().getAsInt() - s.min()) / (double) (s.max() - s.min()),
                    part -> s.set().accept(s.min() + (int) Math.round(part * (s.max() - s.min()))));
            y += 32;
        }
        int bind = settings.bind();
        int colour = bind == Theme.PEARL ? Theme.PEARL_GLOW : bind == Theme.TURTLE_ESP ? Theme.TURTLE
                : bind == Theme.TRAP_ESP ? Theme.TRAP : bind == Theme.CHAIN_HUD ? Theme.CHAIN
                : bind == Theme.SHARD_INFO ? Theme.SHARD
                : bind == Theme.FPS || bind == Theme.SPOTIFY || bind == Theme.DIRECTION || bind == Theme.PING ? Theme.WIDGET : -1;
        if (colour >= 0) {
            String[] parts = {"Red", "Green", "Blue"};
            for (int c = 0; c < 3; c++) {
                int shift = 16 - c * 8, value = (Theme.get(colour) >>> shift) & 255;
                slider(context, x, y, w - 36, parts[c], "" + value, value / 255.0, part -> Theme.set(colour,
                        (Theme.get(colour) & ~(255 << shift)) | ((int) Math.round(part * 255) << shift)));
                y += 34;
            }
            Draw.round(context, x + w - 30, y - 70, 30, 30, 8, Theme.get(colour));   // preview
        }
        Draw.round(context, x, y, w, 26, 8, Theme.get(inside(mouseX, mouseY, x, y, w, 26) ? Theme.HOVER : Theme.HEADER));
        Draw.text(context, "Key: " + (binding == bind ? "press..." : Theme.keyName(bind)), x + 10, y + 9, Theme.get(Theme.TEXT));
        hits.add(new Hit(x, y, w, 26, button -> binding = bind, null));
        if (bind == Theme.NAME_PROTECT) {
            int by = y + 32;
            Draw.round(context, x, by, w, 26, 8, Theme.get(inside(mouseX, mouseY, x, by, w, 26) ? Theme.HOVER : Theme.HEADER));
            Draw.text(context, "Edit names", x + 10, by + 9, Theme.get(Theme.TEXT));
            hits.add(new Hit(x, by, w, 26, button -> client.setScreen(new NamesScreen(this)), null));
        }
        if (bind == Theme.SCORE) {
            int by = y + 32;
            Draw.round(context, x, by, w, 26, 8, Theme.get(inside(mouseX, mouseY, x, by, w, 26) ? Theme.HOVER : Theme.HEADER));
            Draw.text(context, "Edit text", x + 10, by + 9, Theme.get(Theme.TEXT));
            hits.add(new Hit(x, by, w, 26, button -> client.setScreen(new ScoreScreen(this)), null));
        }
        if (bind == Theme.FPS || bind == Theme.SPOTIFY || bind == Theme.DIRECTION
                || bind == Theme.PING || bind == Theme.TRACKER) {
            boolean team = bind == Theme.PING || bind == Theme.TRACKER;
            // Sits below the colour sliders where there are some
            int by = y + 32;
            Draw.round(context, x, by, w, 26, 8, Theme.get(inside(mouseX, mouseY, x, by, w, 26) ? Theme.HOVER : Theme.HEADER));
            Draw.text(context, team ? "Server and team code" : "Move boxes", x + 10, by + 9, Theme.get(Theme.TEXT));
            hits.add(new Hit(x, by, w, 26, button -> client.setScreen(
                    team ? new FieldsScreen(this, false) : new WidgetMoveScreen(this)), null));
        }
        if (bind == Theme.CHAIN_HUD) {
            int by = y + 32;
            Draw.round(context, x, by, w, 26, 8, Theme.get(inside(mouseX, mouseY, x, by, w, 26) ? Theme.HOVER : Theme.HEADER));
            Draw.text(context, "Move on screen", x + 10, by + 9, Theme.get(Theme.TEXT));
            hits.add(new Hit(x, by, w, 26, button -> client.setScreen(new ChainMoveScreen(this)), null));
        }
    }

    private void colours(DrawContext context, int x, int y, int w) {
        for (int i = 0; i <= 7; i++) {   // menu colours only
            int id = i, ry = y + i * 16;
            boolean reset = i == 7;
            if (i == selected) Draw.round(context, x, ry, 130, 15, 6, Theme.get(Theme.HOVER));
            Draw.text(context, reset ? "Reset all" : Theme.NAMES[i], x + 8, ry + 4, Theme.get(Theme.TEXT));
            if (!reset) Draw.round(context, x + 112, ry + 2, 11, 11, 5, Theme.get(i) | 0xFF000000);
            hits.add(new Hit(x, ry, 130, 15, button -> {
                if (reset) Theme.reset();
                else selected = id;
            }, null));
        }
        String[] names = {"Red", "Green", "Blue", "Opacity"};
        int[] shifts = {16, 8, 0, 24};
        for (int c = 0; c < 4; c++) {
            int shift = shifts[c], min = c == 3 ? 40 : 0;
            int value = (Theme.get(selected) >>> shift) & 255;
            slider(context, x + 138, y + c * 34, w - 138, names[c], "" + value, value / 255.0, part -> {
                int v = Math.max(min, (int) Math.round(part * 255));
                Theme.set(selected, (Theme.get(selected) & ~(255 << shift)) | (v << shift));
            });
        }
    }

    private void slider(DrawContext context, int x, int y, int w, String name, String value, double part, Consumer<Double> set) {
        int track = w - 20, filled = (int) (part * track);
        Draw.round(context, x, y, w, 30, 8, Theme.get(Theme.HEADER));
        Draw.text(context, name, x + 10, y + 7, Theme.get(Theme.TEXT));
        Draw.text(context, value, x + w - 10 - Draw.width(value), y + 7, Theme.get(Theme.DIM));
        Draw.round(context, x + 10, y + 20, track, 4, 2, Theme.get(Theme.TRACK));
        Draw.round(context, x + 10, y + 20, Math.max(4, filled), 4, 2, Theme.get(Theme.ACCENT));
        Draw.glow(context, x + 6 + filled, y + 18, 8, 8, 4, Theme.get(Theme.ACCENT), 1);
        Draw.round(context, x + 6 + filled, y + 18, 8, 8, 4, Theme.get(Theme.TEXT));
        hits.add(new Hit(x, y, w, 30, null, mouseX -> set.accept(Math.max(0, Math.min(1, (mouseX - x - 10) / track)))));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (binding >= 0 && click.button() >= 2) {
            Theme.BINDS[binding] = -100 - click.button();
            binding = -1;
            return true;
        }
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (!inside(mx, my, hit.x(), hit.y(), hit.w(), hit.h())) continue;
            grabX = (int) mx - offsetX;
            grabY = (int) my - offsetY;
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
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (moving) {
            offsetX = (int) click.x() - grabX;
            offsetY = (int) click.y() - grabY;
        } else if (sliding != null) {
            sliding.accept(click.x());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        moving = false;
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
