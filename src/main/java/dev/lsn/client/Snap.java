package dev.lsn.client;

/** Pulls dragged things onto the edges and middle of the screen. */
public final class Snap {
    private Snap() {}

    public static final int GRID = 10;

    /** Nearest grid line, unless Shift is held. Centre points win when close. */
    public static int grid(int value, int centre) {
        if (Theme.down(340)) return value;
        if (Math.abs(value - centre) <= 4) return centre;
        return Math.round(value / (float) GRID) * GRID;
    }

    public static void lines(net.minecraft.client.gui.DrawContext context, int width, int height) {
        for (int x = 0; x < width; x += GRID) context.fill(x, 0, x + 1, height, 0x18FFFFFF);
        for (int y = 0; y < height; y += GRID) context.fill(0, y, width, y + 1, 0x18FFFFFF);
        context.fill(width / 2, 0, width / 2 + 1, height, 0x60FFFFFF);
        context.fill(0, height / 2, width, height / 2 + 1, 0x60FFFFFF);
    }

    public static int to(int value, int... points) {
        for (int point : points) {
            if (Math.abs(value - point) <= 6) return point;
        }
        return value;
    }
}
