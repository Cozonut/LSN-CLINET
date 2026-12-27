package dev.lsn.client.module;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.util.Random;

/** Lights, holly and snow that settles on the menu. */
public final class Christmas {
    public static boolean enabled;
    private static final int COUNT = 140;
    private static final float[][] flakes = new float[COUNT][4];   // x, y, speed, size
    private static final float[] pile = new float[600];            // snow depth along the top of the menu
    private static final Random random = new Random();
    private static boolean started;

    private Christmas() {}

    private static void reset(float[] f, int width, float y) {
        f[0] = random.nextFloat() * width;
        f[1] = y;
        f[2] = 18 + random.nextFloat() * 30;
        f[3] = random.nextInt(4) == 0 ? 2 : 1;
    }

    private static void texture(DrawContext context, String name, int x, int y, int size, int source, int colour) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("lsnclient", "textures/xmas/" + name + ".png"),
                x, y, 0, 0, size, size, source, source, source, source, colour);
    }

    /** x, y, w, h describe the menu window; seconds is the time since the last frame. */
    public static void render(DrawContext context, int x, int y, int w, int h, float seconds) {
        if (!enabled) return;
        int width = context.getScaledWindowWidth(), height = context.getScaledWindowHeight();
        double t = System.currentTimeMillis() / 1000.0;

        // Fairy lights on a sagging wire along the top
        int[] colours = {0xFFFF4B55, 0xFFFFD34E, 0xFF52E07A, 0xFF4FB6FF};
        for (int i = 0; i < w - 24; i++) {
            int sag = (int) (4 * Math.abs(Math.sin(i * Math.PI / 30)));
            context.fill(x + 12 + i, y + 2 + sag, x + 13 + i, y + 3 + sag, 0xFF2F5A38);
            if (i % 30 == 15) {
                int colour = colours[(i / 30) % 4];
                float glow = 0.55f + 0.45f * (float) Math.sin(t * 3 + i);
                texture(context, "bulb", x + 6 + i, y + 2 + sag - 2, 12, 64, (colour & 0xFFFFFF) | ((int) (60 * glow) << 24));
                texture(context, "bulb", x + 8 + i, y + 3 + sag, 8, 64, (colour & 0xFFFFFF) | ((int) (150 + 105 * glow) << 24));
            }
        }
        texture(context, "holly", x + w - 24, y + h - 24, 32, 128, -1);
        texture(context, "holly", x - 10, y + h - 24, 32, 128, -1);
        texture(context, "hat", x + 1, y - 1, 22, 128, -1);

        if (!started) {
            for (float[] f : flakes) reset(f, width, random.nextFloat() * height);
            started = true;
        }
        for (float[] f : flakes) {
            float before = f[1];
            f[1] += f[2] * seconds;
            f[0] += (float) Math.sin(t + f[2]) * 6 * seconds;
            int col = (int) f[0] - x;
            boolean onTop = col > 12 && col < w - 12 && col < pile.length;
            if (onTop && before <= y - pile[col] && f[1] >= y - pile[col]) {
                // Settle, spreading a little to the sides
                for (int d = -3; d <= 3; d++) {
                    int at = col + d;
                    if (at > 11 && at < w - 11) pile[at] = Math.min(8, pile[at] + 0.9f - Math.abs(d) * 0.2f);
                }
                reset(f, width, -4);
                continue;
            }
            if (f[1] > height) reset(f, width, -4);
            int size = (int) f[3];
            context.fill((int) f[0], (int) f[1], (int) f[0] + size, (int) f[1] + size, 0xCCFFFFFF);
        }
        for (int col = 12; col < w - 12 && col < pile.length - 1; col++) {
            int depth = Math.round((pile[col - 1] + pile[col] + pile[col + 1]) / 3);
            if (depth > 0) context.fill(x + col, y - depth, x + col + 1, y + 1, 0xFFF4F8FF);
        }
    }
}
