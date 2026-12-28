package dev.lsn.client;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** A sun or moon that glides into the top right corner and lights up the menu. */
public final class Sky {
    public static int mode = 1;
    public static final String[] MODES = {"Off", "Day", "Sunset", "Night"};

    private Sky() {}

    private static void image(DrawContext context, String name, int x, int y, int w, int h, int sw, int sh, int colour) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("lsnclient", "textures/sky/" + name + ".png"),
                x, y, 0, 0, w, h, sw, sh, sw, sh, colour);
    }

    private static int light() {
        return mode == 1 ? 0xFFE9A0 : mode == 2 ? 0xFF8A3D : 0xA9C4FF;
    }

    private static float eased(float seconds) {
        float left = 1 - Math.min(1, seconds / 1.1f);
        return 1 - left * left * left;
    }

    private static int orbX(DrawContext context, float in) {
        return context.getScaledWindowWidth() - 38 + Math.round((1 - in) * 110);
    }

    /** Sky tint, rays and the orb, drawn behind the menu. age is seconds since it opened. */
    public static void behind(DrawContext context, float age) {
        if (mode == 0) return;
        float in = eased(age);
        int x = orbX(context, in), y = 34, colour = light();
        int tint = mode == 1 ? 0x5AA8FF : mode == 2 ? 0xB0401C : 0x0A1440;
        context.fillGradient(0, 0, context.getScaledWindowWidth(), context.getScaledWindowHeight(),
                ((int) (80 * in) << 24) | tint, tint);
        double t = System.currentTimeMillis() / 1000.0;
        var matrices = context.getMatrices();
        for (int i = 0; i < 9; i++) {
            matrices.pushMatrix();
            matrices.translate(x, y);
            // fan out down and to the left, drifting slowly
            matrices.rotate((float) (1.5 + i * 0.22 + 0.05 * Math.sin(t * 0.6 + i)));
            int alpha = (int) (in * (34 + 18 * Math.sin(t * 1.3 + i * 2)));
            image(context, "ray", 0, -28, 420, 56, 256, 64, (alpha << 24) | colour);
            matrices.popMatrix();
        }
        image(context, "glow", x - 70, y - 70, 140, 140, 128, 128, ((int) (150 * in) << 24) | colour);
        int orb = mode == 3 ? 0xFFFFFFFF : mode == 2 ? 0xFFFFA64D : 0xFFFFFFFF;
        image(context, mode == 3 ? "moon" : "sun", x - 18, y - 18, 36, 36, 128, 128, orb);
    }

    /** Light falling on the menu itself, clipped to the window. */
    public static void reflect(DrawContext context, int x, int y, int w, int h, float age) {
        if (mode == 0) return;
        float in = eased(age);
        int colour = light();
        double pulse = 1 + 0.15 * Math.sin(System.currentTimeMillis() / 700.0);
        context.enableScissor(x + 2, y + 2, x + w - 2, y + h - 2);
        image(context, "glow", x + w - 150, y - 150, 300, 300, 128, 128, ((int) (60 * in * pulse) << 24) | colour);
        image(context, "glow", x + w - 60, y - 40, 120, 80, 128, 128, ((int) (70 * in) << 24) | colour);
        context.disableScissor();
        // bright edge along the side that faces the light
        context.fillGradient(x + w - 2, y + 20, x + w - 1, y + h / 2, ((int) (150 * in) << 24) | colour, colour);
        context.fill(x + w / 2, y, x + w - 22, y + 1, ((int) (90 * in) << 24) | colour);
    }
}
