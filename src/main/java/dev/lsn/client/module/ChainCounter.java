package dev.lsn.client.module;

import dev.lsn.client.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Counts sword hits up to 12. Any damage to you resets it. */
public final class ChainCounter {
    public static boolean enabled;
    public static int count;
    public static int x = 0, y = -16, size = 2;   // offset from the crosshair

    private ChainCounter() {}

    public static void hit() {
        if (enabled && count < 12) count++;
    }

    public static void render(DrawContext context) {
        if (!enabled || count == 0) return;
        draw(context, count);
    }

    public static void draw(DrawContext context, int number) {
        var font = MinecraftClient.getInstance().textRenderer;
        String text = String.valueOf(number);
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(context.getScaledWindowWidth() / 2f + x, context.getScaledWindowHeight() / 2f + y);
        matrices.scale(size * 0.75f, size * 0.75f);
        context.drawText(font, text, -font.getWidth(text) / 2, -4, Theme.get(Theme.CHAIN), false);
        matrices.popMatrix();
    }
}
