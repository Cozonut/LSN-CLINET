package dev.lsn.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;

/** Attribute swap: hit with another hotbar item's attributes, then swap back. */
public class ReaperMacros {
    public int swapBackTicks = 2;                  // 20 ticks = 1 second

    public boolean enabled;
    private int originalSlot = -1;                 // -1 = no swap pending
    private int timer;

    public void onAttack(MinecraftClient mc, PlayerEntity attacker) {
        // Ignore the integrated server's copy of the player
        if (!enabled || attacker != mc.player || originalSlot != -1) return;

        int current = mc.player.getInventory().getSelectedSlot();
        int axe = findAxeSlot(mc);
        if (axe == -1 || axe == current) return;

        originalSlot = current;
        timer = swapBackTicks;
        select(mc, axe);
    }

    // First axe in the hotbar (slots 0-8), or -1 if there isn't one
    private int findAxeSlot(MinecraftClient mc) {
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).isIn(ItemTags.AXES)) return i;
        }
        return -1;
    }

    // Runs even when toggled off, so a pending swap back always finishes
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) {
            originalSlot = -1;
            return;
        }
        if (originalSlot != -1 && --timer <= 0) {
            select(mc, originalSlot);
            originalSlot = -1;
        }
    }

    private void select(MinecraftClient mc, int slot) {
        mc.player.getInventory().setSelectedSlot(slot);
        mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(slot));
    }
}
