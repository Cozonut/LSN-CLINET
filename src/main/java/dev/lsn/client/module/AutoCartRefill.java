package dev.lsn.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** After you place a TNT minecart, moves a spare into the same hotbar slot. */
public class AutoCartRefill {
    public boolean enabled;
    public int delayTicks = 1;

    private int watchedSlot = -1;   // hotbar slot that last held a cart
    private int timer = -1;         // -1 = no refill pending

    public void onTick(MinecraftClient mc) {
        if (!enabled || mc.player == null || mc.currentScreen != null) {
            watchedSlot = -1;
            timer = -1;
            return;
        }
        var inventory = mc.player.getInventory();
        int selected = inventory.getSelectedSlot();
        var held = inventory.getStack(selected);

        if (held.isOf(Items.TNT_MINECART)) {
            watchedSlot = selected;
            timer = -1;
            return;
        }
        if (timer == -1) {
            // The held cart just disappeared, so it was used
            if (selected == watchedSlot && held.isEmpty()) timer = delayTicks;
            else if (selected == watchedSlot) watchedSlot = -1;
            if (timer == -1) return;
        }
        if (timer-- > 0) return;

        // Slots 9-35 are the main inventory
        for (int i = 9; i < 36; i++) {
            if (inventory.getStack(i).isOf(Items.TNT_MINECART)
                    && inventory.getStack(watchedSlot).isEmpty()) {
                mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId,
                        i, watchedSlot, SlotActionType.SWAP, mc.player);
                break;
            }
        }
        watchedSlot = -1;
        timer = -1;
    }
}
