package dev.lsn.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.Vec3d;

/** Smart attribute swap: only swaps to your axe when the player you hit is blocking. */
public final class ShieldBreaker {
    public static boolean enabled;
    public static int swapBackTicks = 2;
    private static int originalSlot = -1, timer;

    private ShieldBreaker() {}

    public static void onAttack(MinecraftClient mc, PlayerEntity attacker, Entity target) {
        if (!enabled || attacker != mc.player || originalSlot != -1) return;
        if (!(target instanceof PlayerEntity player) || !player.isBlocking()) return;

        // A shield only protects the front, so check they are facing you
        Vec3d toYou = new Vec3d(mc.player.getX() - player.getX(), 0, mc.player.getZ() - player.getZ());
        if (toYou.dotProduct(Vec3d.fromPolar(0, player.getYaw())) <= 0) return;

        var inventory = mc.player.getInventory();
        if (inventory.getStack(inventory.getSelectedSlot()).isIn(ItemTags.AXES)) return;
        for (int i = 0; i < 9; i++) {
            if (!inventory.getStack(i).isIn(ItemTags.AXES)) continue;
            originalSlot = inventory.getSelectedSlot();
            timer = swapBackTicks;
            select(mc, i);
            return;
        }
    }

    public static void onTick(MinecraftClient mc) {
        if (mc.player == null) {
            originalSlot = -1;
        } else if (originalSlot != -1 && --timer <= 0) {
            select(mc, originalSlot);
            originalSlot = -1;
        }
    }

    private static void select(MinecraftClient mc, int slot) {
        mc.player.getInventory().setSelectedSlot(slot);
        mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(slot));
    }
}
