package dev.lsn.client;

/** Pulls dragged things onto the edges and middle of the screen. */
public final class Snap {
    private Snap() {}

    public static int to(int value, int... points) {
        for (int point : points) {
            if (Math.abs(value - point) <= 6) return point;
        }
        return value;
    }
}
