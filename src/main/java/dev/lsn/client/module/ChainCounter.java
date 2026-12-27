package dev.lsn.client.module;

import dev.lsn.client.Theme;
import net.minecraft.client.gui.DrawContext;

/** Counts sword hits up to 12. Any damage to you resets it. */
public final class ChainCounter {
    public static boolean enabled;
    public static int count;
    public static int x = 0, y = -16, size = 2;   // offset from the crosshair

    private ChainCounter() {}

    private static long lastHit;
    // Bold pixel digits, so resource packs can't change the look
    private static final String[] DIGITS = {
            ".####.##..####..####..####..##.####.", "..##...###....##....##....##..######",
            ".####.##..##....##...##...##..######", "#####.....##..###.....##....#######.",
            "...##...###..####.##.##.######...##.", "########....#####.....##....#######.",
            ".####.##....#####.##..####..##.####.", "######....##...##...##...##....##...",
            ".####.##..##.####.##..####..##.####.", ".####.##..##.#####....##....##.####."};

    public static void hit() {
        if (!enabled) return;
        count = Math.min(12, count + 1);
        lastHit = System.currentTimeMillis();
    }

    public static void render(DrawContext context) {
        if (System.currentTimeMillis() - lastHit > 15_000) count = 0;
        if (enabled && count > 0) draw(context, count);
    }

    public static void draw(DrawContext context, int number) {
        String text = String.valueOf(number);
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(context.getScaledWindowWidth() / 2f + x, context.getScaledWindowHeight() / 2f + y);
        matrices.scale(size * 0.75f, size * 0.75f);
        int left = -(text.length() * 7 - 1) / 2;
        for (int d = 0; d < text.length(); d++) {
            String bits = DIGITS[text.charAt(d) - '0'];
            for (int i = 0; i < bits.length(); i++) {
                if (bits.charAt(i) != '#') continue;
                int px = left + d * 7 + i % 6, py = i / 6 - 3;
                context.fill(px, py, px + 1, py + 1, Theme.get(Theme.CHAIN));
            }
        }
        matrices.popMatrix();
    }
}
