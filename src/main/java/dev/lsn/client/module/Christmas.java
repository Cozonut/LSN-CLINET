package dev.lsn.client.module;

import dev.lsn.client.Draw;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.util.Random;

/** Menu styles: seasons with falling particles, plus Modern and Retro. */
public final class Christmas {
    public static int mode = 0;
    public static final String[] MODES = {"Normal", "Christmas", "Summer", "Fall", "Spring", "Modern", "Retro"};
    private static final int COUNT = 120;
    private static final float[][] flakes = new float[COUNT][4];   // x, y, speed, size
    private static final float[] pile = new float[600];
    private static final Random random = new Random();
    private static int lastMode = -1;

    private Christmas() {}

    private static void reset(float[] f, int width, float y) {
        f[0] = random.nextFloat() * width;
        f[1] = y;
        f[2] = 16 + random.nextFloat() * 26;
        f[3] = 2 + random.nextInt(3);
    }

    private static void texture(DrawContext context, String name, int x, int y, int size, int source, int colour) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("lsnclient", "textures/xmas/" + name + ".png"),
                x, y, 0, 0, size, size, source, source, source, source, colour);
    }

    public static void render(DrawContext context, int x, int y, int w, int h, float seconds) {
        int width = context.getScaledWindowWidth(), height = context.getScaledWindowHeight();
        double t = System.currentTimeMillis() / 1000.0;
        if (mode != lastMode) {
            lastMode = mode;
            java.util.Arrays.fill(pile, 0);
            for (float[] f : flakes) reset(f, width, random.nextFloat() * height);
        }
        if (mode == 0) return;
        if (mode == 5) {   // modern: a single clean accent line
            context.fill(x + 30, y + h - 2, x + w - 30, y + h - 1, 0x90FFFFFF);
            return;
        }
        if (mode == 6) {   // retro: scanlines and a chunky border
            for (int row = y; row < y + h; row += 3) context.fill(x, row, x + w, row + 1, 0x30000000);
            context.fill(x - 3, y - 3, x + w + 3, y, 0xFFC0C0C0);
            context.fill(x - 3, y + h, x + w + 3, y + h + 3, 0xFF606060);
            context.fill(x - 3, y, x, y + h, 0xFFC0C0C0);
            context.fill(x + w, y, x + w + 3, y + h, 0xFF606060);
            return;
        }
        int[][] palettes = {{0xE6FFFFFF}, {0xD0FFE66B, 0xD0FFC93C}, {0xE6E0701E, 0xE6C23B22, 0xE6D9A520},
                {0xE6FFB7D5, 0xE6FF8FBF, 0xE6FFFFFF}};
        int[] palette = palettes[mode - 1];
        boolean piles = mode == 1 || mode == 3;   // snow and leaves settle
        boolean rises = mode == 2;                // fireflies drift upwards

        // A garland along the top in the season's colours
        int[] bulbs = {0xFFFF4B55, 0xFFFFD34E, 0xFF52E07A, 0xFF4FB6FF};
        for (int i = 0; i < w - 28; i++) {
            int sag = (int) (4 * Math.abs(Math.sin(i * Math.PI / 30)));
            context.fill(x + 14 + i, y + 2 + sag, x + 15 + i, y + 3 + sag, mode == 3 ? 0xFF7A4A24 : 0xFF2F6A3C);
            if (i % 30 != 15) continue;
            int colour = mode == 1 ? bulbs[(i / 30) % 4] : palette[(i / 30) % palette.length];
            if (mode == 1) {
                texture(context, "bulb", x + 10 + i, y + 3 + sag, 8, 64,
                        (colour & 0xFFFFFF) | ((int) (190 + 65 * Math.sin(t * 3 + i)) << 24));
            } else {
                Draw.round(context, x + 11 + i, y + 2 + sag, 7, 7, 3, colour | 0xFF000000);
                Draw.round(context, x + 13 + i, y + 4 + sag, 3, 3, 1, 0xFFFFF2B0);
            }
        }
        if (mode == 1) {
            texture(context, "holly", x + w - 24, y + h - 24, 32, 128, -1);
            texture(context, "holly", x - 10, y + h - 24, 32, 128, -1);
            texture(context, "hat", x + 1, y - 1, 22, 128, -1);
        }

        for (int n = 0; n < COUNT; n++) {
            float[] f = flakes[n];
            float before = f[1];
            f[1] += (rises ? -0.6f : 1) * f[2] * seconds;
            f[0] += (float) Math.sin(t * 1.3 + n) * (mode == 1 ? 6 : 18) * seconds;
            int col = (int) f[0] - x;
            if (piles && col > 16 && col < w - 16 && col < pile.length && before <= y - pile[col] && f[1] >= y - pile[col]) {
                for (int d = -3; d <= 3; d++) {
                    int at = col + d;
                    if (at > 15 && at < w - 15) pile[at] = Math.min(7, pile[at] + 0.9f - Math.abs(d) * 0.2f);
                }
                reset(f, width, -4);
                continue;
            }
            if (f[1] > height + 5 || f[1] < -6) reset(f, width, rises ? height : -4);
            int size = (int) f[3], colour = palette[n % palette.length];
            if (rises) {
                Draw.round(context, (int) f[0] - 2, (int) f[1] - 2, size + 4, size + 4, size, colour & 0x40FFFFFF);
            }
            Draw.round(context, (int) f[0], (int) f[1], size, mode >= 3 ? Math.max(2, size - 1) : size, size / 2, colour);
        }
        if (!piles) return;
        for (int col = 16; col < w - 16 && col < pile.length - 1; col++) {
            int depth = Math.round((pile[col - 1] + pile[col] + pile[col + 1]) / 3);
            if (depth > 0) context.fill(x + col, y - depth, x + col + 1, y + 1, mode == 1 ? 0xFFF4F8FF : palette[(col / 5) % palette.length]);
        }
    }
}
