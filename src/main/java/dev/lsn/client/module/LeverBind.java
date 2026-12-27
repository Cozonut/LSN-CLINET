package dev.lsn.client.module;

import dev.lsn.client.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** Press the key: open inventory, move levers to a hotbar slot, close. */
public class LeverBind {
    public boolean enabled;
    public int delayTicks = 2;

    private int step, timer;
    private boolean wasDown;

    public void onTick(MinecraftClient mc) {
        if (mc.player == null) {
            step = 0;
            return;
        }
        int key = Theme.BINDS[Theme.LEVER];
        boolean down = enabled && key > 0 && mc.currentScreen == null
                && (InputUtil.isKeyPressed(mc.getWindow(), key)
                // UK keyboards send 162, not 92, for the backslash beside left Shift
                || key == 92 && InputUtil.isKeyPressed(mc.getWindow(), 162));
        boolean pressed = down && !wasDown;
        wasDown = down;

        if (step == 0) {
            if (pressed && !mc.player.getAbilities().creativeMode && findLevers(mc) != -1) {
                mc.setScreen(new InventoryScreen(mc.player));
                step = 1;
                timer = delayTicks;
            }
            return;
        }
        if (!(mc.currentScreen instanceof InventoryScreen)) {
            step = 0;   // you closed it yourself
            return;
        }
        if (timer-- > 0) return;

        if (step == 1) {
            int from = findLevers(mc);
            if (from != -1) {
                mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId,
                        from, Theme.leverSlot - 1, SlotActionType.SWAP, mc.player);
            }
            step = 2;
            timer = delayTicks;
        } else {
            mc.player.closeHandledScreen();
            step = 0;
        }
    }

    // Main inventory slot holding levers, or -1. Nothing to do if the target already has them.
    private int findLevers(MinecraftClient mc) {
        var inventory = mc.player.getInventory();
        if (inventory.getStack(Theme.leverSlot - 1).isOf(Items.LEVER)) return -1;
        for (int i = 9; i < 36; i++) {
            if (inventory.getStack(i).isOf(Items.LEVER)) return i;
        }
        return -1;
    }
}
