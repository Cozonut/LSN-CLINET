package dev.lsn.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Replaces the sidebar with a Lifesteal-style one using your own text. */
public final class Scoreboard {
    public static boolean enabled;
    public static int lobby = 0;   // 1 = Rank and Players instead of Kills and Coins
    public static final String[] LABELS = {"Name", "Kills", "Coins", "Gems", "Rank", "Players"};
    public static final String[] values = {"", "18", "120.1K", "1,943", "Legend+", "1,138"};

    private Scoreboard() {}

    public static void render(DrawContext context) {
        if (!enabled) return;
        var mc = MinecraftClient.getInstance();
        var font = mc.textRenderer;
        String name = values[0].isEmpty() ? mc.getSession().getUsername() : values[0];
        String[][] rows = lobby == 1
                ? new String[][]{{"Rank: ", values[4]}, {"Players: ", values[5]}, {"Gems: ", values[3]}}
                : new String[][]{{"Kills: ", values[1]}, {"Coins: ", values[2]}, {"Gems: ", values[3]}};
        int[] bullets = {0xFFFF5555, 0xFFFFFF55, 0xFF00AA00};
        int[] colours = {lobby == 1 ? 0xFFAA55FF : 0xFFFF7777, 0xFFFFFF55, 0xFF00AA00};

        int width = Math.max(font.getWidth(name), font.getWidth("Lifesteal.net"));
        for (String[] row : rows) width = Math.max(width, font.getWidth("• " + row[0] + row[1]));
        width += 6;
        int x = context.getScaledWindowWidth() - width - 2, y = context.getScaledWindowHeight() / 2 - 40;

        context.fill(x, y, x + width, y + 11, 0x80203060);
        context.fill(x, y + 11, x + width, y + 76, 0x50000000);
        context.drawCenteredTextWithShadow(font, "§lLifesteal", x + width / 2, y + 2, 0xFFFF5555);
        context.drawTextWithShadow(font, name, x + 3, y + 18, 0xFFCC2222);
        for (int i = 0; i < 3; i++) {
            int ry = y + 29 + i * 10;
            context.drawTextWithShadow(font, "•", x + 3, ry, bullets[i]);
            int tx = x + 3 + font.getWidth("• ");
            context.drawTextWithShadow(font, rows[i][0], tx, ry, 0xFFFFFFFF);
            context.drawTextWithShadow(font, rows[i][1], tx + font.getWidth(rows[i][0]), ry, colours[i]);
        }
        context.drawTextWithShadow(font, "Lifesteal.net", x + 3, y + 65, 0xFFCC2222);
    }
}
