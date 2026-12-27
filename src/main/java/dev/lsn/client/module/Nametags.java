package dev.lsn.client.module;

import dev.lsn.client.Draw;
import dev.lsn.client.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;

import java.util.*;

/** Rounded nametags with gear, exact durability, health, ping, distance and totem pops. */
public final class Nametags {
    public static boolean enabled;
    public static int range = 64;
    public static int tagSize = 100, itemSize = 100, numberSize = 100;   // percent
    public static final Map<UUID, Integer> pops = new HashMap<>();
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD,
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND};

    private Nametags() {}

    public static void render(DrawContext context, float tickProgress) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!enabled || mc.world == null || mc.player == null) return;
        var camera = mc.gameRenderer.getCamera();
        Vec3d eye = camera.getCameraPos();
        Vec3d forward = Vec3d.fromPolar(camera.getPitch(), camera.getYaw());

        List<PlayerEntity> players = new ArrayList<>(mc.world.getPlayers());
        // Far ones first, so nearer tags sit on top and don't swap order
        players.sort(Comparator.comparingDouble((PlayerEntity p) -> -mc.player.squaredDistanceTo(p)));
        for (PlayerEntity player : players) {
            float distance = mc.player.distanceTo(player);
            if (player == mc.player || !player.isAlive() || distance > range) continue;
            Vec3d head = player.getLerpedPos(tickProgress).add(0, player.getHeight() + 0.45, 0);
            if (head.subtract(eye).dotProduct(forward) <= 0) continue;   // behind you
            Vec3d screen = mc.gameRenderer.project(head);
            float x = (float) ((screen.x + 1) / 2 * context.getScaledWindowWidth());
            float y = (float) ((1 - screen.y) / 2 * context.getScaledWindowHeight());

            var matrices = context.getMatrices();
            matrices.pushMatrix();
            matrices.translate(x, y);
            matrices.scale(0.85f, 0.85f);
            draw(context, mc, player, distance);
            matrices.popMatrix();
        }
    }

    // Draws one tag with its bottom centre at 0, 0
    private static void draw(DrawContext context, MinecraftClient mc, PlayerEntity player, float distance) {
        var entry = mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
        int popped = pops.getOrDefault(player.getUuid(), 0);
        String name = player.getName().getString() + "  ";
        String health = (int) Math.ceil(player.getHealth() + player.getAbsorptionAmount()) + "  ";
        String rest = (entry == null ? "" : entry.getLatency() + "ms  ") + String.format("%.1fm", distance);
        var matrices = context.getMatrices();
        String popText = popped > 0 ? "  -" + popped : "";

        int width = Draw.width(name) + Draw.width(health) + Draw.width(rest) + Draw.width(popText) + 12;
        int x = -width / 2;
        float tag = tagSize / 100f, item = itemSize / 100f, number = 0.7f * numberSize / 100f;
        matrices.pushMatrix();
        matrices.scale(tag, tag);
        Draw.round(context, x, -14, width, 14, 6, Theme.get(Theme.PANEL));
        x += 6;
        Draw.text(context, name, x, -11, Theme.get(Theme.TEXT));
        x += Draw.width(name);
        Draw.text(context, health, x, -11, 0xFF55FF55);
        x += Draw.width(health);
        Draw.text(context, rest, x, -11, Theme.get(Theme.DIM));
        Draw.text(context, popText, x + Draw.width(rest), -11, 0xFFFFAA00);

        matrices.popMatrix();
        matrices.pushMatrix();
        matrices.translate(0, -14 * tag - 2);   // sit just above the name bar
        matrices.scale(item, item);

        List<ItemStack> items = new ArrayList<>();
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getEquippedStack(slot);
            if (!stack.isEmpty()) items.add(stack);
        }
        // Spread items out when the numbers are large
        int gap = Math.max(20, Math.round(28 * number / item));
        int left = -items.size() * gap / 2;
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            int ix = left + i * gap + (gap - 16) / 2;
            context.drawItem(stack, ix, -17);
            context.drawStackOverlay(mc.textRenderer, stack, ix, -17);   // stack count
            if (!stack.isDamageable()) continue;

            int remaining = stack.getMaxDamage() - stack.getDamage();
            float part = remaining / (float) stack.getMaxDamage();
            int colour = part > 0.5f ? 0xFF55FF55 : part > 0.2f ? 0xFFFFFF55 : 0xFFFF5555;
            String text = String.valueOf(remaining);
            matrices.pushMatrix();
            matrices.translate(ix + 8, -18 - 9 * number / item);
            matrices.scale(number / item, number / item);
            context.drawCenteredTextWithShadow(mc.textRenderer, text, 0, 0, colour);
            matrices.popMatrix();
        }
        matrices.popMatrix();
    }
}
