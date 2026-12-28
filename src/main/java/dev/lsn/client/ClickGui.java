package dev.lsn.client;

import dev.lsn.client.module.*;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.text.Text;

import java.util.*;
import java.util.function.*;

public class ClickGui extends Screen {
    private static final int W = 430, H = 250, SIDE = 108;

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
    private record Hit(int x, int y, int w, int h, IntConsumer click, BiConsumer<Double, Double> drag) {}

    private final List<Category> categories;
    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Float> fade = new HashMap<>(), hover = new HashMap<>();
    private Module settings;
    private BiConsumer<Double, Double> sliding;
    private boolean moving;
    private int grabX, grabY, binding = -1;
    private float step, open, skyAge, slide = 1;
    private String shownPage = "";
    private boolean greeted;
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
                        new Module("Shield Breaker", "Axe when blocked", () -> ShieldBreaker.enabled, () -> ShieldBreaker.enabled = !ShieldBreaker.enabled,
                                List.of(new Slider("Swap back", () -> ShieldBreaker.swapBackTicks, v -> ShieldBreaker.swapBackTicks = v, 1, 10)), Theme.SHIELD),
                        new Module("No Friend Damage", "Spares friends", () -> Friends.noDamage, () -> Friends.noDamage = !Friends.noDamage, List.of(), Theme.NOFRIEND),
                        new Module("Aim Optimiser", "Tracks who you hit", () -> AimOptimiser.enabled, () -> AimOptimiser.enabled = !AimOptimiser.enabled,
                                List.of(new Slider("Slow by", () -> AimOptimiser.slow, v -> AimOptimiser.slow = v, 5, 90, "%"),
                                        new Slider("Within", () -> AimOptimiser.range, v -> AimOptimiser.range = v, 2, 20, "m"),
                                        new Slider("Pull back", () -> AimOptimiser.pull, v -> AimOptimiser.pull = v, 1, 20, ""),
                                        new Slider("Water only", () -> AimOptimiser.waterOnly, v -> AimOptimiser.waterOnly = v, 0, 1, "")), Theme.AIM),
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
                        new Module("Honorable", "Mace tune", () -> Honorable.enabled, () -> Honorable.enabled = !Honorable.enabled,
                                List.of(new Slider("Volume", () -> Honorable.volume, v -> Honorable.volume = v, 0, 100, "%")), Theme.HONOR),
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
                        new Module("Tracers", "Lines to players", () -> Tracers.enabled, () -> Tracers.enabled = !Tracers.enabled,
                                List.of(new Slider("Range", () -> Tracers.range, v -> Tracers.range = v, 16, 256, "m")), Theme.TRACERS),
                        new Module("Scoreboard", "Custom sidebar", () -> Scoreboard.enabled, () -> Scoreboard.enabled = !Scoreboard.enabled,
                                List.of(new Slider("Lobby layout", () -> Scoreboard.lobby, v -> Scoreboard.lobby = v, 0, 1, "")), Theme.SCORE),
                        new Module("HUD", "On-screen list", () -> Theme.hud, () -> Theme.hud = !Theme.hud, List.of(), Theme.HUD))),
                new Category("Cosmetics", List.of(
                        new Module("Cape", "Two designs", () -> Cape.enabled, () -> Cape.enabled = !Cape.enabled,
                                List.of(new Slider("Style", () -> Cosmetics.cape, v -> Cosmetics.cape = v, 0, Cosmetics.CAPES.length - 1, "cape")), Theme.CAPE),
                        new Module("Bandana", "Flags and art", () -> Headband.enabled, () -> Headband.enabled = !Headband.enabled,
                                List.of(new Slider("Design", () -> Headband.country, v -> Headband.country = v, 0,
                                        Headband.COUNTRIES.length - 1, "")), Theme.HEADBAND),
                        new Module("Hat", "Halo, crown...", () -> Cosmetics.hatOn, () -> Cosmetics.hatOn = !Cosmetics.hatOn,
                                List.of(new Slider("Style", () -> Cosmetics.hat, v -> Cosmetics.hat = v, 0, Cosmetics.HATS.length - 1, "hat")), Theme.HAT),
                        new Module("Wings", "Flapping wings", () -> Cosmetics.wingsOn, () -> Cosmetics.wingsOn = !Cosmetics.wingsOn,
                                List.of(new Slider("Style", () -> Cosmetics.wings, v -> Cosmetics.wings = v, 0, Cosmetics.WINGS.length - 1, "wings")), Theme.WINGS),
                        new Module("Pet", "A floating friend", () -> Cosmetics.petOn, () -> Cosmetics.petOn = !Cosmetics.petOn,
                                List.of(new Slider("Style", () -> Cosmetics.pet, v -> Cosmetics.pet = v, 0, Cosmetics.PETS.length - 1, "pet")), Theme.PET),
                        new Module("Emote", "Press Y in F5", () -> Cosmetics.emoteOn, () -> Cosmetics.emoteOn = !Cosmetics.emoteOn,
                                List.of(new Slider("Style", () -> Cosmetics.emote, v -> Cosmetics.emote = v, 0, Cosmetics.EMOTES.length - 1, "emote")), Theme.EMOTE))),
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
        float seconds = (now - last) / 1e9f;
        step = 1 - (float) Math.exp(-14 * Math.min(0.1f, seconds));
        last = now;
        open += (1 - open) * step;

        // The window eases up into place when opened
        int x = (width - W) / 2 + offsetX, y = (height - H) / 2 + offsetY + Math.round((1 - open) * 14);
        int accent = Theme.get(Theme.ACCENT), text = Theme.get(Theme.TEXT), dim = Theme.get(Theme.DIM);

        skyAge += Math.min(0.1f, seconds);
        Sky.behind(context, skyAge);
        Draw.bubble(context, x, y, W, H, 18, Theme.get(Theme.PANEL));

        // Logo and name
        Draw.round(context, x + 10, y + 10, 24, 24, 7, accent);
        Draw.text(context, "LSN", x + 13, y + 18, Theme.get(Theme.PANEL) | 0xFF000000);
        Draw.text(context, "LSN Client", x + 40, y + 13, text);
        Draw.text(context, "Version 1.0", x + 40, y + 24, dim);
        hits.add(new Hit(x, y, SIDE, 38, button -> moving = true, null));

        Draw.text(context, "FEATURES", x + 14, y + 42, Draw.alpha(dim, 0.7f));
        Draw.text(context, "OTHER", x + 14, y + 168, Draw.alpha(dim, 0.7f));
        for (int i = 0; i <= categories.size() + 1; i++) {
            int id = i, ty = y + (i < categories.size() ? 52 + i * 19 : 178 + (i - categories.size()) * 19);
            String name = i < categories.size() ? categories.get(i).name() : i == categories.size() ? "Customise" : "Friends";
            float on = ease(fade, "tab" + i, page == i);
            float over = ease(hover, "tab" + i, inside(mouseX, mouseY, x + 8, ty, SIDE - 14, 17));
            if (on > 0.05f || over > 0.05f) {
                Draw.round(context, x + 8, ty, SIDE - 14, 17, 8, Draw.alpha(
                        Draw.blend(Theme.get(Theme.HOVER), accent, on * 0.45f), Math.max(on, over)));
            }
            icon(context, i, x + 15, ty + 5, Draw.blend(dim, accent, on));
            Draw.text(context, name, x + 28, ty + 5, Draw.blend(dim, text, Math.max(on, over)));
            hits.add(new Hit(x + 8, ty, SIDE - 14, 17, button -> {
                if (id > categories.size()) {
                    client.setScreen(new FieldsScreen(this, true));
                    return;
                }
                Sounds.click(1.2f);
                page = id;
                settings = null;
                binding = -1;
            }, null));
        }

        // Who is playing
        String user = client.getSession().getUsername();
        Draw.bubble(context, x + 8, y + 220, SIDE - 14, 22, 9, Theme.get(Theme.HEADER));
        Draw.round(context, x + 12, y + 223, 16, 16, 6, accent);
        Draw.text(context, user.substring(0, 1).toUpperCase(), x + 17, y + 227, text);
        Draw.text(context, user.length() > 11 ? user.substring(0, 11) : user, x + 32, y + 227, text);

        int cx = x + SIDE + 6, cw = W - SIDE - 16;
        Draw.bubble(context, cx, y + 10, cw, 26, 10, Theme.get(Theme.HEADER));
        String title = settings != null ? settings.name() : page < categories.size() ? categories.get(page).name() : "Customise";
        String info = settings != null ? settings.info() : "";

        if (!greeted) {
            greeted = true;
            Sounds.chime(1.2f);
        }
        String now2 = page + (settings == null ? "" : settings.name());
        if (!now2.equals(shownPage)) {
            shownPage = now2;
            slide = 0;
        }
        slide += (1 - slide) * step * 0.8f;
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate((1 - slide) * 18, 0);
        if (page == categories.size()) {
            colours(context, cx, y + 44, cw);
        } else if (settings != null) {
            if (categories.get(page).name().equals("Cosmetics")) {
                settingsPage(context, mouseX, mouseY, cx, y + 44, 148);
                preview(context, cx + 154, y + 44, cw - 154, H - 52);
            } else {
                settingsPage(context, mouseX, mouseY, cx, y + 44, cw);
            }
            Draw.text(context, "Back", cx + cw - 30, y + 19, accent);
            hits.add(new Hit(cx + cw - 40, y + 10, 40, 26, button -> {
                settings = null;
                binding = -1;
            }, null));
        } else {
            List<Module> modules = categories.get(page).modules();
            boolean cosmetics = categories.get(page).name().equals("Cosmetics");
            int card = cosmetics ? 148 : (cw - 8) / 2;
            int high = cosmetics ? 29 : 40, gap = cosmetics ? 32 : 46, columns = cosmetics ? 1 : 2;
            for (int i = 0; i < modules.size(); i++) {
                Module m = modules.get(i);
                int mx = cx + (i % columns) * (card + 8), my = y + 44 + (i / columns) * gap;
                boolean over = inside(mouseX, mouseY, mx, my, card, high);
                if (over) info = m.info() + "  (right click: settings)";
                float on = ease(fade, m.name(), m.on().getAsBoolean());
                float lift = ease(hover, m.name(), over);
                int base = Draw.blend(Theme.get(Theme.HEADER), Theme.get(Theme.HOVER), lift);
                // Enabled cards take a tint of the accent and an accent-coloured name
                Draw.bubble(context, mx, my, card, high, 10, Draw.blend(base, accent, on * 0.2f));
                Draw.round(context, mx + card - 14, my + 8, 6, 6, 3, Draw.blend(Theme.get(Theme.TRACK), accent, on));
                Draw.text(context, m.name(), mx + 10, my + (cosmetics ? 4 : 9), Draw.blend(text, accent, on));
                Draw.text(context, m.info(), mx + 10, my + (cosmetics ? 17 : 24), dim);
                hits.add(new Hit(mx, my, card, high, button -> {
                    if (button == 0) m.toggle().run();
                    else if (button == 1) {
                        Sounds.click(1.4f);
                        settings = m;
                    }
                }, null));
            }
        }
        matrices.popMatrix();
        boolean onCosmetics = page < categories.size() && categories.get(page).name().equals("Cosmetics");
        if (onCosmetics && settings == null) preview(context, cx + 154, y + 44, cw - 154, H - 52);
        if (slide < 0.99f) {
            Draw.round(context, cx - 2, y + 40, cw + 6, H - 46, 10, Draw.alpha(Theme.get(Theme.PANEL), 1 - slide));
        }
        icon(context, page, cx + 10, y + 20, accent);
        Draw.text(context, title, cx + 22, y + 19, text);
        if (!info.isEmpty() && settings == null) Draw.text(context, info, cx + 32 + Draw.width(title), y + 19, dim);
        Sky.reflect(context, x, y, W, H, skyAge);
        Christmas.render(context, x, y, W, H, Math.min(0.1f, seconds));
    }

    private static float spin = 25;

    /** Your own player wearing everything. Drag sideways to turn a full circle. */
    private void preview(DrawContext context, int x, int y, int w, int h) {
        Draw.bubble(context, x, y, w, h, 12, Theme.get(Theme.HEADER));
        if (client.player == null) return;
        var state = client.getEntityRenderDispatcher().getAndUpdateRenderState(client.player, 1);
        state.light = 15728880;
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyYaw = 180 + spin;
            living.relativeHeadYaw = 0;
            living.pitch = 0;
        }
        context.addEntity(state, h * 0.34f, new Vector3f(0, state.height / 2 + 0.06f, 0),
                new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(), x, y, x + w, y + h);
        Draw.text(context, "Drag to spin", x + w / 2 - Draw.width("Drag to spin") / 2, y + h - 14, Theme.get(Theme.DIM));
        hits.add(new Hit(x, y, w, h, null, (mx, my) -> {
            if (!Double.isNaN(grabbed)) spin += (float) (mx - grabbed) * 2;
            grabbed = mx;
        }));
    }

    private static double grabbed = Double.NaN;

    private float ease(Map<String, Float> map, String key, boolean target) {
        float value = map.getOrDefault(key, 0f);
        value += ((target ? 1 : 0) - value) * step;
        map.put(key, value);
        return value;
    }

    private void settingsPage(DrawContext context, int mouseX, int mouseY, int x, int y, int w) {
        for (Slider s : settings.sliders()) {
            slider(context, x, y, w, s.name(), label(s),
                    (s.get().getAsInt() - s.min()) / (double) (s.max() - s.min()),
                    part -> s.set().accept(s.min() + (int) Math.round(part * (s.max() - s.min()))));
            y += 32;
        }
        int bind = settings.bind();
        int colour = bind == Theme.PEARL ? Theme.PEARL_GLOW : bind == Theme.TURTLE_ESP ? Theme.TURTLE
                : bind == Theme.TRAP_ESP ? Theme.TRAP : bind == Theme.CHAIN_HUD ? Theme.CHAIN
                : bind == Theme.SHARD_INFO ? Theme.SHARD : bind == Theme.TRACERS ? Theme.TRACER
                : bind == Theme.FPS || bind == Theme.SPOTIFY || bind == Theme.DIRECTION || bind == Theme.PING ? Theme.WIDGET : -1;
        if (colour >= 0) {
            spectrum(context, x, y, w - 36, colour);
            Draw.round(context, x + w - 30, y, 30, 30, 8, Theme.get(colour));   // preview
            y += 78;
        }
        Draw.bubble(context, x, y, w, 26, 10, Theme.get(inside(mouseX, mouseY, x, y, w, 26) ? Theme.HOVER : Theme.HEADER));
        Draw.text(context, "Key: " + (binding == bind ? "press..." : Theme.keyName(bind)), x + 10, y + 9, Theme.get(Theme.TEXT));
        hits.add(new Hit(x, y, w, 26, button -> binding = bind, null));
        if (bind == Theme.NAME_PROTECT) {
            int by = y + 32;
            Draw.bubble(context, x, by, w, 26, 10, Theme.get(inside(mouseX, mouseY, x, by, w, 26) ? Theme.HOVER : Theme.HEADER));
            Draw.text(context, "Edit names", x + 10, by + 9, Theme.get(Theme.TEXT));
            hits.add(new Hit(x, by, w, 26, button -> client.setScreen(new NamesScreen(this)), null));
        }
        if (bind == Theme.SCORE) {
            int by = y + 32;
            Draw.bubble(context, x, by, w, 26, 10, Theme.get(inside(mouseX, mouseY, x, by, w, 26) ? Theme.HOVER : Theme.HEADER));
            Draw.text(context, "Edit text", x + 10, by + 9, Theme.get(Theme.TEXT));
            hits.add(new Hit(x, by, w, 26, button -> client.setScreen(new ScoreScreen(this)), null));
        }
        if (bind == Theme.FPS || bind == Theme.SPOTIFY || bind == Theme.DIRECTION
                || bind == Theme.PING || bind == Theme.TRACKER) {
            boolean team = bind == Theme.PING || bind == Theme.TRACKER;
            // Sits below the colour sliders where there are some
            int by = y + 32;
            Draw.bubble(context, x, by, w, 26, 10, Theme.get(inside(mouseX, mouseY, x, by, w, 26) ? Theme.HOVER : Theme.HEADER));
            Draw.text(context, team ? "Server and team code" : "Move boxes", x + 10, by + 9, Theme.get(Theme.TEXT));
            hits.add(new Hit(x, by, w, 26, button -> client.setScreen(
                    team ? new FieldsScreen(this, false) : new WidgetMoveScreen(this)), null));
        }
        if (bind == Theme.CHAIN_HUD) {
            int by = y + 32;
            Draw.bubble(context, x, by, w, 26, 10, Theme.get(inside(mouseX, mouseY, x, by, w, 26) ? Theme.HOVER : Theme.HEADER));
            Draw.text(context, "Move on screen", x + 10, by + 9, Theme.get(Theme.TEXT));
            hits.add(new Hit(x, by, w, 26, button -> client.setScreen(new ChainMoveScreen(this)), null));
        }
    }

    private void colours(DrawContext context, int x, int y, int w) {
        int[] menu = {0, 1, 2, 3, 4, 5, 6, Theme.RIM};
        for (int n = 0; n <= menu.length; n++) {
            boolean reset = n == menu.length;
            int i = reset ? -1 : menu[n];
            int id = i, ry = y + n * 16;
            if (i == selected) Draw.round(context, x, ry, 130, 15, 6, Theme.get(Theme.HOVER));
            Draw.text(context, reset ? "Reset all" : Theme.NAMES[i], x + 8, ry + 4, Theme.get(Theme.TEXT));
            if (!reset) Draw.round(context, x + 112, ry + 2, 11, 11, 5, Theme.get(i) | 0xFF000000);
            hits.add(new Hit(x, ry, 130, 15, button -> {
                if (reset) Theme.reset();
                else selected = id;
            }, null));
        }
        spectrum(context, x + 138, y, w - 138, selected);
        Draw.bubble(context, x + 138, y + 116, w - 138, 20, 9, Theme.get(Theme.HEADER));
        Draw.text(context, "Style: " + Christmas.MODES[Christmas.mode], x + 148, y + 122, Theme.get(Theme.TEXT));
        hits.add(new Hit(x + 138, y + 116, w - 138, 20, button -> {
            // left click goes forward, right click goes back
            Christmas.mode = (Christmas.mode + (button == 1 ? 6 : 1)) % 7;
            Sounds.click(1.5f);
        }, null));
        toggle(context, x + 138, y + 140, w - 138, "Sounds", Sounds.enabled, () -> Sounds.enabled = !Sounds.enabled);
        Draw.bubble(context, x + 138, y + 164, w - 138, 20, 9, Theme.get(Theme.HEADER));
        Draw.text(context, "Sky effect: " + Sky.MODES[Sky.mode], x + 148, y + 170, Theme.get(Theme.TEXT));
        hits.add(new Hit(x + 138, y + 164, w - 138, 20, button -> {
            Sky.mode = (Sky.mode + 1) % Sky.MODES.length;
            skyAge = 0;   // replay the glide
            Sounds.click(1.3f);
        }, null));
        int alpha = Theme.get(selected) >>> 24;
        slider(context, x + 138, y + 80, w - 138, "Opacity", "" + alpha, alpha / 255.0, part -> {
            int v = Math.max(40, (int) Math.round(part * 255));
            Theme.set(selected, (Theme.get(selected) & 0xFFFFFF) | (v << 24));
        });
    }

    // Hue and saturation are remembered so they survive dragging brightness to black
    private static final Map<Integer, float[]> HSB = new HashMap<>();

    private void spectrum(DrawContext context, int x, int y, int w, int id) {
        int rgb = Theme.get(id) & 0xFFFFFF;
        float[] hsb = HSB.get(id);
        if (hsb == null || (java.awt.Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF) != rgb) {
            hsb = java.awt.Color.RGBtoHSB(rgb >> 16, (rgb >> 8) & 255, rgb & 255, null);
            HSB.put(id, hsb);
        }
        float[] c = hsb;
        for (int i = 0; i < w; i++) {   // hue left to right, fading to white at the bottom
            context.fillGradient(x + i, y, x + i + 1, y + 58, java.awt.Color.HSBtoRGB(i / (float) w, 1, 1), 0xFFFFFFFF);
            context.fill(x + i, y + 63, x + i + 1, y + 72, java.awt.Color.HSBtoRGB(c[0], c[1], i / (float) (w - 1)));
        }
        Draw.round(context, x + (int) (c[0] * (w - 1)) - 3, y + (int) ((1 - c[1]) * 57) - 3, 7, 7, 3, 0xFF000000);
        Draw.round(context, x + (int) (c[0] * (w - 1)) - 2, y + (int) ((1 - c[1]) * 57) - 2, 5, 5, 2, 0xFF000000 | rgb);
        Draw.round(context, x + (int) (c[2] * (w - 1)) - 2, y + 61, 4, 13, 2, 0xFFFFFFFF);

        hits.add(new Hit(x, y, w, 58, null, (mx, my) -> {
            c[0] = (float) Math.max(0, Math.min(0.999, (mx - x) / (w - 1)));
            c[1] = 1 - (float) Math.max(0, Math.min(1, (my - y) / 57));
            if (c[2] < 0.15f) c[2] = 1;   // picking a hue on black would look like nothing happened
            apply(id, c);
        }));
        hits.add(new Hit(x, y + 61, w, 13, null, (mx, my) -> {
            c[2] = (float) Math.max(0, Math.min(1, (mx - x) / (w - 1)));
            apply(id, c);
        }));
    }

    private static void apply(int id, float[] c) {
        Theme.set(id, (Theme.get(id) & 0xFF000000) | (java.awt.Color.HSBtoRGB(c[0], c[1], c[2]) & 0xFFFFFF));
    }

    private void toggle(DrawContext context, int x, int y, int w, String name, boolean on, Runnable flip) {
        Draw.bubble(context, x, y, w, 20, 9, Theme.get(Theme.HEADER));
        Draw.text(context, name, x + 10, y + 6, Theme.get(Theme.TEXT));
        Draw.round(context, x + w - 30, y + 5, 20, 10, 5, Theme.get(on ? Theme.ACCENT : Theme.TRACK));
        Draw.round(context, x + w - (on ? 19 : 29), y + 6, 8, 8, 4, Theme.get(Theme.TEXT));
        hits.add(new Hit(x, y, w, 20, button -> {
            flip.run();
            Sounds.click(on ? 0.9f : 1.5f);
        }, null));
    }

    private void slider(DrawContext context, int x, int y, int w, String name, String value, double part, Consumer<Double> set) {
        int track = w - 20, filled = (int) (part * track);
        Draw.bubble(context, x, y, w, 30, 10, Theme.get(Theme.HEADER));
        Draw.text(context, name, x + 10, y + 7, Theme.get(Theme.TEXT));
        Draw.text(context, value, x + w - 10 - Draw.width(value), y + 7, Theme.get(Theme.DIM));
        Draw.round(context, x + 10, y + 20, track, 4, 2, Theme.get(Theme.TRACK));
        Draw.round(context, x + 10, y + 20, Math.max(4, filled), 4, 2, Theme.get(Theme.ACCENT));
        Draw.glow(context, x + 6 + filled, y + 18, 8, 8, 4, Theme.get(Theme.ACCENT), 1);
        Draw.round(context, x + 6 + filled, y + 18, 8, 8, 4, Theme.get(Theme.TEXT));
        hits.add(new Hit(x, y, w, 30, null, (mouseX, mouseY) -> set.accept(Math.max(0, Math.min(1, (mouseX - x - 10) / track)))));
    }

    private static final String[] ICONS = {
            "......#.....#.....#..#.#...#....#.#.##..##",   // sword
            "..###..#...#.#..#..#.#..##...#...#..###..",    // tool ring
            "..###..#...#.#.#.#.#...#..###............",    // eye
            "...#.....###..#######.#####...###....#...",    // gem
            "###.######.###.........###.######.###....",    // boxes
            ".#...#.###.###.#...#........#####.......#",    // team
            "..###...#####.###.##.######....###....#..",    // palette
            ".##.##.#######.#####...###.....#.........."};  // heart

    private void icon(DrawContext context, int which, int x, int y, int colour) {
        String bits = ICONS[Math.min(which, ICONS.length - 1)];
        for (int i = 0; i < Math.min(49, bits.length()); i++) {
            if (bits.charAt(i) == '#') context.fill(x + i % 7, y + i / 7, x + i % 7 + 1, y + i / 7 + 1, colour);
        }
    }

    private static String label(Slider s) {
        int v = s.get().getAsInt();
        if (s.name().equals("Design")) return Headband.COUNTRIES[v];
        return switch (s.unit()) {
            case "cape" -> Cosmetics.CAPES[v];
            case "hat" -> Cosmetics.HATS[v];
            case "wings" -> Cosmetics.WINGS[v];
            case "pet" -> Cosmetics.PETS[v];
            case "emote" -> Cosmetics.EMOTES[v];
            default -> v + s.unit();
        };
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
                sliding.accept(mx, my);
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
            sliding.accept(click.x(), click.y());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        moving = false;
        sliding = null;
        grabbed = Double.NaN;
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
