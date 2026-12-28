package dev.lsn.client;

import net.minecraft.client.gui.DrawContext;

/** A sun or moon that glides into the top right corner. Drawn in code, no picture files. */
public final class Sky {
    public static int mode = 1;
    public static final String[] MODES = {"Off", "Day", "Sunset", "Night"};

    private Sky() {}

    private static int light() {
        return mode == 1 ? 0xFFE9A0 : mode == 2 ? 0xFF8A3D : 0xA9C4FF;
    }

    private static float eased(float seconds) {
        float left = 1 - Math.min(1, seconds / 1.1f);
        return 1 - left * left * left;
    }

    private static void disc(DrawContext context, int x, int y, int r, int argb) {
        Draw.round(context, x - r, y - r, r * 2, r * 2, r, argb);
    }

    public static void behind(DrawContext context, float age) {
        if (mode == 0) return;
        float in = eased(age);
        int width = context.getScaledWindowWidth();
        int x = width - 38 + Math.round((1 - in) * 110), y = 34, colour = light();
        int tint = mode == 1 ? 0x5AA8FF : mode == 2 ? 0xB0401C : 0x0A1440;
        context.fillGradient(0, 0, width, context.getScaledWindowHeight(), ((int) (70 * in) << 24) | tint, tint);

        double t = System.currentTimeMillis() / 1000.0;
        var matrices = context.getMatrices();
        for (int ray = 0; ray < 11; ray++) {
            matrices.pushMatrix();
            matrices.translate(x, y);
            matrices.rotate((float) (1.45 + ray * 0.19 + 0.04 * Math.sin(t * 0.5 + ray)));
            double shimmer = 0.7 + 0.3 * Math.sin(t * 1.4 + ray * 2.3);
            int length = 230 + (ray * 67) % 170;
            // Many short pieces that widen and fade make a soft beam
            for (int s = 0; s < 40; s++) {
                float u = s / 40f;
                int from = 16 + (int) (u * length), to = 16 + (int) ((s + 1) / 40f * length);
                int alpha = (int) (in * shimmer * 22 * (1 - u) * (1 - u));
                for (int layer = 3; layer >= 1; layer--) {
                    int half = Math.max(1, (int) ((2 + u * 16) * layer / 3));
                    context.fill(from, -half, to, half, (alpha << 24) | colour);
                }
            }
            matrices.popMatrix();
        }
        for (int i = 8; i >= 1; i--) disc(context, x, y, 16 + i * 5, ((int) (13 * in) << 24) | colour);
        if (mode == 3) {
            disc(context, x, y, 17, 0xFFDEE6F5);
            disc(context, x - 5, y - 4, 4, 0xFFC0CAE0);
            disc(context, x + 6, y + 5, 5, 0xFFC4CDE2);
            disc(context, x + 5, y - 8, 2, 0xFFBEC8DE);
            disc(context, x - 6, y + 8, 3, 0xFFC0CAE0);
        } else {
            disc(context, x, y, 18, mode == 2 ? 0xFFFF9A3D : 0xFFFFE889);
            disc(context, x, y, 14, mode == 2 ? 0xFFFFC46B : 0xFFFFF6C8);
        }
    }

    /** A thin line of light on the edges of the menu that face the sky. */
    public static void reflect(DrawContext context, int x, int y, int w, int h, float age) {
        if (mode == 0) return;
        int colour = light();
        float in = eased(age);
        for (int i = 0; i < 60; i++) {
            int alpha = (int) (in * 140 * (1 - i / 60f));
            context.fill(x + w - 20 - i * 2, y + 1, x + w - 18 - i * 2, y + 2, (alpha << 24) | colour);
            context.fill(x + w - 2, y + 20 + i, x + w - 1, y + 21 + i, (alpha << 24) | colour);
        }
    }
}
