package dev.lsn.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** Refills the offhand (and a hotbar slot) with totems while the inventory is open. */
public class AutoInvTotem {
    public boolean enabled;
    public int delayTicks = 2;
    public int hotbarSlot = 9;    // 0 = offhand only
    public int autoOpen = 0;      // 1 = open the inventory by itself
    public int closeTicks = 2;

    private int timer, closeTimer;
    private boolean wasOpen, openedByUs;

    public void onTick(MinecraftClient mc) {
        if (!enabled || mc.player == null || mc.player.getAbilities().creativeMode) {
            wasOpen = openedByUs = false;
            return;
        }
        if (mc.currentScreen instanceof InventoryScreen) {
            if (!wasOpen) {
                wasOpen = true;
                timer = delayTicks;
                closeTimer = closeTicks;
            }
            if (timer > 0) {
                timer--;
                return;
            }
            int[] move = nextMove(mc);
            if (move != null) {
                mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId,
                        move[0], move[1], SlotActionType.SWAP, mc.player);
                timer = delayTicks;
                closeTimer = closeTicks;
            } else if (openedByUs && closeTimer-- <= 0) {
                mc.player.closeHandledScreen();
                openedByUs = false;
            }
            return;
        }
        wasOpen = openedByUs = false;
        if (autoOpen == 1 && mc.currentScreen == null && nextMove(mc) != null) {
            mc.setScreen(new InventoryScreen(mc.player));
            openedByUs = true;
        }
    }

    // {screen slot, swap button} for the next totem to move, or null. Button 40 is the offhand.
    private int[] nextMove(MinecraftClient mc) {
        var inventory = mc.player.getInventory();
        if (!mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
            for (int i = 35; i >= 0; i--) {
                // Screen slots 36-44 are the hotbar
                if (inventory.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return new int[]{i < 9 ? i + 36 : i, 40};
            }
        } else if (hotbarSlot > 0 && !inventory.getStack(hotbarSlot - 1).isOf(Items.TOTEM_OF_UNDYING)) {
            for (int i = 9; i < 36; i++) {
                if (inventory.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return new int[]{i, hotbarSlot - 1};
            }
        }
        return null;
    }
}
