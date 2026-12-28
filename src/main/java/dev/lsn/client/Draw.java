package dev.lsn.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Smooth rounded shapes, glow and the bundled font. */
public final class Draw {
    private static final Identifier CIRCLE = Identifier.of("lsnclient", "textures/circle.png");

    private Draw() {}

    private static Text styled(String text) {
        if (dev.lsn.client.module.Christmas.mode == 6) return Text.literal(text);   // retro uses the game font
        // One font file per GUI scale keeps the letters sharp
        int scale = Math.max(2, Math.min(4, (int) MinecraftClient.getInstance().getWindow().getScaleFactor()));
        var font = new StyleSpriteSource.Font(Identifier.of("lsnclient", "ui" + scale));
        return Text.literal(text).styled(style -> style.withFont(font));
    }

    public static void text(DrawContext context, String text, int x, int y, int colour) {
        context.drawText(MinecraftClient.getInstance().textRenderer, styled(text), x, y, colour, false);
    }

    public static int width(String text) {
        return MinecraftClient.getInstance().textRenderer.getWidth(styled(text));
    }

    /** Rounded rectangle drawn at real screen pixels, with softened corners. */
    public static void round(DrawContext context, int x, int y, int w, int h, int radius, int colour) {
        int style = dev.lsn.client.module.Christmas.mode;
        if (style == 6) radius = 0;
        else if (style == 5) radius = Math.min(radius, 4);
        float scale = (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.scale(1 / scale, 1 / scale);
        int left = Math.round(x * scale), top = Math.round(y * scale);
        int right = Math.round((x + w) * scale), bottom = Math.round((y + h) * scale);
        int r = Math.min(Math.round(radius * scale), Math.min(right - left, bottom - top) / 2);

        context.fill(left + r, top, right - r, bottom, colour);
        context.fill(left, top + r, left + r, bottom - r, colour);
        context.fill(right - r, top + r, right, bottom - r, colour);
        for (int cx = 0; cx < 2; cx++) {
            for (int cy = 0; cy < 2; cy++) {
                context.drawTexture(RenderPipelines.GUI_TEXTURED, CIRCLE, cx == 0 ? left : right - r,
                        cy == 0 ? top : bottom - r, cx * 32, cy * 32, r, r, 32, 32, 64, 64, colour);
            }
        }
        matrices.popMatrix();
    }

    /** Glassy bubble: a thin bright rim, the fill, then a faint shine along the top. */
    public static void bubble(DrawContext context, int x, int y, int w, int h, int radius, int fill) {
        int mode = dev.lsn.client.module.Christmas.mode;
        if (mode != 5 && mode != 6) radius = Math.min(h / 2, radius + 7);
        round(context, x, y, w, h, radius, Theme.get(Theme.RIM));
        round(context, x + 1, y + 1, w - 2, h - 2, radius - 1, fill | 0xF0000000);
    }

    /** Soft halo made of faint, progressively larger shapes. */
    public static void glow(DrawContext context, int x, int y, int w, int h, int radius, int colour, float strength) {
        if (strength <= 0.01f) return;
        for (int i = 3; i >= 1; i--) {
            round(context, x - i * 2, y - i * 2, w + i * 4, h + i * 4, radius + i * 2, alpha(colour, 0.07f * strength));
        }
    }

    public static int alpha(int colour, float amount) {
        int a = Math.round((colour >>> 24) * Math.max(0, Math.min(1, amount)));
        return (colour & 0xFFFFFF) | (a << 24);
    }

    public static int blend(int a, int b, float t) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int from = (a >>> shift) & 255, to = (b >>> shift) & 255;
            result |= Math.round(from + (to - from) * t) << shift;
        }
        return result;
    }
}
