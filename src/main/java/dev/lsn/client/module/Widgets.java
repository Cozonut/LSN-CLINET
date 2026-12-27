package dev.lsn.client.module;

import dev.lsn.client.Draw;
import dev.lsn.client.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Three matching boxes: FPS, Spotify song and facing direction. */
public final class Widgets {
    public static final boolean[] enabled = new boolean[3];
    public static final int[][] pos = {{5, 320}, {60, 320}, {260, 320}};
    public static final int[] width = {50, 50, 30};
    private static final String[] WAYS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    private Widgets() {}

    private static String text(int id) {
        var mc = MinecraftClient.getInstance();
        if (id == 0) return mc.getCurrentFps() + " FPS";
        if (id == 1) return Spotify.song();
        float yaw = mc.player == null ? 0 : mc.player.getYaw();
        // Minecraft's yaw 0 is south, so turn it half way round to make 0 north
        float heading = ((yaw + 180) % 360 + 360) % 360;
        return WAYS[Math.round(heading / 45) % 8];
    }

    public static void render(DrawContext context) {
        Spotify.keepRunning(enabled[1]);
        for (int i = 0; i < 3; i++) {
            if (enabled[i]) draw(context, i);
        }
    }

    public static void draw(DrawContext context, int id) {
        String text = text(id);
        width[id] = Draw.width(text) + 18;
        // Stay on screen whatever the window size
        int x = Math.max(0, Math.min(pos[id][0], context.getScaledWindowWidth() - width[id]));
        int y = Math.max(0, Math.min(pos[id][1], context.getScaledWindowHeight() - 18));
        Draw.bubble(context, x, y, width[id], 18, 8, Theme.get(Theme.PANEL));
        Draw.round(context, x + 4, y + 4, 3, 10, 1, Theme.get(Theme.WIDGET));
        Draw.text(context, text, x + 11, y + 5, Theme.get(Theme.WIDGET));
    }
}
