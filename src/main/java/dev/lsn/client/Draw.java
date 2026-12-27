package dev.lsn.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Smooth rounded shapes, glow and the bundled font. */
public final class Draw {
    private Draw() {}

    private static Text styled(String text) {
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
        float scale = (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.scale(1 / scale, 1 / scale);
        int left = Math.round(x * scale), top = Math.round(y * scale);
        int right = Math.round((x + w) * scale), bottom = Math.round((y + h) * scale);
        int r = Math.min(Math.round(radius * scale), Math.min(right - left, bottom - top) / 2);

        context.fill(left, top + r, right, bottom - r, colour);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            double inset = r - Math.sqrt(r * (double) r - dy * dy);
            int whole = (int) Math.ceil(inset);
            int edge = alpha(colour, (float) (whole - inset));
            for (int row : new int[]{top + i, bottom - 1 - i}) {
                context.fill(left + whole, row, right - whole, row + 1, colour);
                if (whole > 0) {
                    context.fill(left + whole - 1, row, left + whole, row + 1, edge);
                    context.fill(right - whole, row, right - whole + 1, row + 1, edge);
                }
            }
        }
        matrices.popMatrix();
    }

    /** Soft halo made of faint, progressively larger shapes. */
    public static void glow(DrawContext context, int x, int y, int w, int h, int radius, int colour, float strength) {
        if (strength <= 0.01f) return;
        for (int i = 6; i >= 1; i--) {
            round(context, x - i, y - i, w + i * 2, h + i * 2, radius + i, alpha(colour, 0.045f * strength));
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
