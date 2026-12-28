package dev.lsn.client;

import dev.lsn.client.module.ChainCounter;
import dev.lsn.client.module.*;
import dev.lsn.client.module.NameProtect;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;

/** Every colour in the client, stored as 0xAARRGGBB and saved to the config folder. */
public final class Theme {
    public static final int ACCENT = 0, PANEL = 1, HEADER = 2, HOVER = 3, TRACK = 4, TEXT = 5, DIM = 6, TURTLE = 7, TRAP = 8, CHAIN = 9, PEARL_GLOW = 10, SHARD = 11, WIDGET = 12, TRACER = 13, RIM = 14;
    public static final String[] NAMES = {"Accent", "Window", "Cards", "Hover", "Slider track", "Text", "Dim text", "Turtle glow", "Trap ESP", "Chain number", "Pearl glow", "Shard bar", "Widget colour", "Tracers", "Bubble rim"};
    private static final int[] DEFAULTS = {
            0xFFE5383B, 0xF2150C0F, 0xFF22161A, 0xFF302025, 0xFF343846, 0xFFF0F2F8, 0xFF8B90A0, 0xFF3DFF7A, 0xFFFFA020, 0xFF000000, 0xFF9B45FF, 0xFFFF8833, 0xFF9B45FF, 0xC0FFFFFF, 0xFF4A3238};
    private static final int[] COLOURS = DEFAULTS.clone();

    public static boolean hud = true;   // on-screen module list

    // Keybinds, -1 = none. Defaults: 5 and Left Ctrl
    public static final int REAPER = 0, SPEAR = 1, CART = 2, PEARL = 3, HUD = 4, TURTLE_ESP = 5, LEVER = 6, TOTEM = 7, TRAP_ESP = 8, NAMETAGS = 9, CHAIN_HUD = 10, NAME_PROTECT = 11, CAPE = 12, CANNON = 13, SHARD_INFO = 14, SCORE = 15, FREECAM = 16, ANTIDROP = 17, AIM = 18, FPS = 19, SPOTIFY = 20, DIRECTION = 21, PING = 22, TRACKER = 23, NOFRIEND = 24, TRACERS = 25, HEADBAND = 26, HAT = 27, WINGS = 28, PET = 29, EMOTE = 30, SHIELD = 31, HONOR = 32;
    public static final int[] BINDS = {53, 341, -1, -1, -1, -1, 92, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -102, -1, -1, -1, -1, -1, -1, -1, 89, -1, -1};

    // Negative codes of -100 and below are mouse buttons
    public static boolean down(int code) {
        var window = MinecraftClient.getInstance().getWindow();
        if (code <= -100) return GLFW.glfwGetMouseButton(window.getHandle(), -100 - code) == GLFW.GLFW_PRESS;
        return code > 0 && InputUtil.isKeyPressed(window, code);
    }

    public static String keyName(int module) {
        if (BINDS[module] == -1) return "none";
        if (BINDS[module] <= -100) return "Mouse " + (-99 - BINDS[module]);
        return InputUtil.Type.KEYSYM.createFromCode(BINDS[module]).getLocalizedText().getString();
    }

    public static int leverSlot = 5;    // LeverBind's hotbar slot, 1-9

    private Theme() {}


    public static int get(int i) { return COLOURS[i]; }

    public static void set(int i, int argb) { COLOURS[i] = argb; }

    public static void reset() { System.arraycopy(DEFAULTS, 0, COLOURS, 0, DEFAULTS.length); }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("lsnclient-colours.txt");
    }

    public static void save() {
        StringBuilder out = new StringBuilder();
        for (int colour : COLOURS) out.append(Integer.toHexString(colour)).append('\n');
        out.append(hud).append('\n').append("binds=");
        for (int key : BINDS) out.append(key).append(',');
        out.append("\nleverslot=").append(leverSlot);
        out.append("\nchain=").append(ChainCounter.x).append(',').append(ChainCounter.y).append(',').append(ChainCounter.size);
        out.append("\nname=").append(NameProtect.ownName);
        for (int i = 0; i < 6; i++) out.append("\nfriend=").append(NameProtect.real[i]).append('=').append(NameProtect.fake[i]);
        out.append("\nextra=").append(Nametags.tagSize).append(',').append(Nametags.itemSize).append(',')
                .append(Nametags.numberSize).append(',').append(AimOptimiser.slow).append(',')
                .append(AimOptimiser.range).append(',').append(Freecam.speed).append(',').append(Scoreboard.lobby);
        for (int i = 0; i < Scoreboard.values.length; i++) out.append("\nscore=").append(i).append('=').append(Scoreboard.values[i]);
        out.append("\nwidgets=");
        for (int[] p : Widgets.pos) out.append(p[0]).append(',').append(p[1]).append(',');
        out.append(Team.pingSeconds).append(',').append(Team.trackFrom).append(',').append(Friends.noDamage ? 1 : 0);
        out.append("\nfriends=").append(String.join(",", Friends.names));
        out.append("\nteamurl=").append(Team.url).append("\nteamcode=").append(Team.code);
        out.append("\ncos=").append(Headband.country).append(',').append(Headband.enabled ? 1 : 0).append(',').append(Tracers.range);
        out.append("\ncos2=").append(Cosmetics.cape).append(',').append(Cape.enabled ? 1 : 0).append(',')
                .append(Cosmetics.hat).append(',').append(Cosmetics.hatOn ? 1 : 0).append(',')
                .append(Cosmetics.wings).append(',').append(Cosmetics.wingsOn ? 1 : 0).append(',')
                .append(Cosmetics.pet).append(',').append(Cosmetics.petOn ? 1 : 0).append(',')
                .append(Cosmetics.emote).append(',').append(Cosmetics.emoteOn ? 1 : 0);
        out.append("\nui=").append(Christmas.mode).append(',').append(Sounds.enabled ? 1 : 0);
        out.append("\nsky=").append(Sky.mode).append(',').append(Honorable.volume);
        out.append("\naim=").append(AimOptimiser.pull).append(',').append(AimOptimiser.waterOnly);
        try {
            Files.writeString(file(), out.toString());
        } catch (Exception e) {
            System.err.println("LSN CLIENT could not save colours: " + e);
        }
    }

    public static void load() {
        try {
            if (!Files.exists(file())) return;
            int colour = 0, friend = 0;
            for (String raw : Files.readAllLines(file())) {
                String line = raw.trim();
                if (line.startsWith("aim=")) {
                    String[] n = line.substring(4).split(",");
                    AimOptimiser.pull = Integer.parseInt(n[0]);
                    AimOptimiser.waterOnly = Integer.parseInt(n[1]);
                } else if (line.startsWith("sky=")) {
                    String[] n = line.substring(4).split(",");
                    Sky.mode = Math.max(0, Math.min(3, Integer.parseInt(n[0])));
                    Honorable.volume = Integer.parseInt(n[1]);
                } else if (line.startsWith("ui=")) {
                    String[] n = line.substring(3).split(",");
                    Christmas.mode = Math.max(0, Math.min(6, Integer.parseInt(n[0])));
                    Sounds.enabled = n[1].equals("1");
                } else if (line.startsWith("cos2=")) {
                    String[] n = line.substring(5).split(",");
                    Cosmetics.cape = Integer.parseInt(n[0]);
                    Cape.enabled = n[1].equals("1");
                    Cosmetics.hat = Integer.parseInt(n[2]);
                    Cosmetics.hatOn = n[3].equals("1");
                    Cosmetics.wings = Integer.parseInt(n[4]);
                    Cosmetics.wingsOn = n[5].equals("1");
                    Cosmetics.pet = Integer.parseInt(n[6]);
                    Cosmetics.petOn = n[7].equals("1");
                    Cosmetics.emote = Integer.parseInt(n[8]);
                    Cosmetics.emoteOn = n[9].equals("1");
                } else if (line.startsWith("cos=")) {
                    String[] n = line.substring(4).split(",");
                    Headband.country = Math.max(0, Math.min(Headband.COUNTRIES.length - 1, Integer.parseInt(n[0])));
                    Headband.enabled = n[1].equals("1");
                    Tracers.range = Integer.parseInt(n[2]);
                } else if (line.startsWith("widgets=")) {
                    String[] n = line.substring(8).split(",");
                    for (int i = 0; i < 6; i++) Widgets.pos[i / 2][i % 2] = Integer.parseInt(n[i]);
                    Team.pingSeconds = Integer.parseInt(n[6]);
                    Team.trackFrom = Integer.parseInt(n[7]);
                    Friends.noDamage = n[8].equals("1");
                } else if (line.startsWith("friends=")) {
                    String[] n = line.substring(8).split(",", -1);
                    for (int i = 0; i < Math.min(n.length, Friends.names.length); i++) Friends.names[i] = n[i];
                } else if (line.startsWith("teamurl=")) {
                    Team.url = line.substring(8);
                } else if (line.startsWith("teamcode=")) {
                    Team.code = line.substring(9);
                } else if (line.startsWith("extra=")) {
                    String[] n = line.substring(6).split(",");
                    Nametags.tagSize = Integer.parseInt(n[0]);
                    Nametags.itemSize = Integer.parseInt(n[1]);
                    Nametags.numberSize = Integer.parseInt(n[2]);
                    AimOptimiser.slow = Integer.parseInt(n[3]);
                    AimOptimiser.range = Integer.parseInt(n[4]);
                    Freecam.speed = Integer.parseInt(n[5]);
                    Scoreboard.lobby = Integer.parseInt(n[6]);
                } else if (line.startsWith("score=")) {
                    String[] pair = line.substring(6).split("=", 2);
                    if (pair.length == 2) Scoreboard.values[Integer.parseInt(pair[0])] = pair[1];
                } else if (line.startsWith("name=")) {
                    NameProtect.ownName = line.substring(5);
                } else if (line.startsWith("friend=")) {
                    String[] pair = line.substring(7).split("=", -1);
                    if (pair.length == 2 && friend < 6) {
                        NameProtect.real[friend] = pair[0];
                        NameProtect.fake[friend++] = pair[1];
                    }
                } else if (line.startsWith("chain=")) {
                    String[] parts = line.substring(6).split(",");
                    ChainCounter.x = Integer.parseInt(parts[0]);
                    ChainCounter.y = Integer.parseInt(parts[1]);
                    ChainCounter.size = Integer.parseInt(parts[2]);
                } else if (line.startsWith("leverslot=")) {
                    leverSlot = Math.max(1, Math.min(9, Integer.parseInt(line.substring(10))));
                } else if (line.startsWith("binds=")) {
                    String[] keys = line.substring(6).split(",");
                    for (int i = 0; i < Math.min(keys.length, BINDS.length); i++) BINDS[i] = Integer.parseInt(keys[i].trim());
                } else if (line.equals("true") || line.equals("false")) {
                    hud = Boolean.parseBoolean(line);
                } else if (colour < COLOURS.length) {
                    COLOURS[colour++] = Integer.parseUnsignedInt(line, 16);
                }
            }
        } catch (Exception e) {
            System.err.println("LSN CLIENT could not load colours: " + e);
        }
    }
}
