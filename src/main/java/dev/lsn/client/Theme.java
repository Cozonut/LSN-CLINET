package dev.lsn.client;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Every colour in the client, stored as 0xAARRGGBB and saved to the config folder. */
public final class Theme {
    public static final int ACCENT = 0, PANEL = 1, HEADER = 2, HOVER = 3, TRACK = 4, TEXT = 5, DIM = 6;
    public static final String[] NAMES = {"Accent", "Panel", "Header", "Hover", "Slider track", "Text", "Dim text"};
    private static final int[] DEFAULTS = {
            0xFF6C6CD4, 0xE61E1E22, 0xF2252529, 0xFF3A3A40, 0xFF343846, 0xFFF0F2F8, 0xFF8B90A0};
    private static final int[] COLOURS = DEFAULTS.clone();

    public static boolean hud = true;   // on-screen module list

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
        out.append(hud).append('\n');
        try {
            Files.writeString(file(), out.toString());
        } catch (Exception e) {
            System.err.println("LSN CLIENT could not save colours: " + e);
        }
    }

    public static void load() {
        try {
            if (!Files.exists(file())) return;
            var lines = Files.readAllLines(file());
            for (int i = 0; i < Math.min(lines.size(), COLOURS.length); i++) {
                COLOURS[i] = Integer.parseUnsignedInt(lines.get(i).trim(), 16);
            }
            if (lines.size() > COLOURS.length) hud = Boolean.parseBoolean(lines.get(COLOURS.length).trim());
        } catch (Exception e) {
            System.err.println("LSN CLIENT could not load colours: " + e);
        }
    }
}
