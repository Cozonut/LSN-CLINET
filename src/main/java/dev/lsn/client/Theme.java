package dev.lsn.client;

import dev.lsn.client.module.ChainCounter;
import dev.lsn.client.module.*;
import dev.lsn.client.module.NameProtect;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.util.InputUtil;

import java.nio.file.Files;
import java.nio.file.Path;

/** Every colour in the client, stored as 0xAARRGGBB and saved to the config folder. */
public final class Theme {
    public static final int ACCENT = 0, PANEL = 1, HEADER = 2, HOVER = 3, TRACK = 4, TEXT = 5, DIM = 6, TURTLE = 7, TRAP = 8, CHAIN = 9, PEARL_GLOW = 10, SHARD = 11;
    public static final String[] NAMES = {"Accent", "Window", "Cards", "Hover", "Slider track", "Text", "Dim text", "Turtle glow", "Trap ESP", "Chain number", "Pearl glow", "Shard bar"};
    private static final int[] DEFAULTS = {
            0xFF9B45FF, 0xF0121015, 0xFF1D1B22, 0xFF2A2732, 0xFF343846, 0xFFF0F2F8, 0xFF8B90A0, 0xFF3DFF7A, 0xFFFFA020, 0xFF000000, 0xFF9B45FF, 0xFFFF8833};
    private static final int[] COLOURS = DEFAULTS.clone();

    public static boolean hud = true;   // on-screen module list

    // Keybinds, -1 = none. Defaults: 5 and Left Ctrl
    public static final int REAPER = 0, SPEAR = 1, CART = 2, PEARL = 3, HUD = 4, TURTLE_ESP = 5, LEVER = 6, TOTEM = 7, TRAP_ESP = 8, NAMETAGS = 9, CHAIN_HUD = 10, NAME_PROTECT = 11, CAPE = 12, CANNON = 13, SHARD_INFO = 14, SCORE = 15, FREECAM = 16, ANTIDROP = 17, AIM = 18;
    public static final int[] BINDS = {53, 341, -1, -1, -1, -1, 92, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1};

    public static String keyName(int module) {
        if (BINDS[module] < 0) return "none";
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
                if (line.startsWith("extra=")) {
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
