package dev.lsn.client.module;

import dev.lsn.client.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

/** Tap the key: swap to spear, jab, swap back. Hold it: repeat. */
public class SpearSwap {
    private static final TagKey<Item> SPEARS = TagKey.of(RegistryKeys.ITEM, Identifier.ofVanilla("spears"));

    public boolean enabled;
    public int repeatTicks = 15;
    public int swapBackTicks = 2;

    private int originalSlot = -1;
    private int backTimer, cooldown;
    private boolean wasDown;

    public void onStartTick(MinecraftClient mc) {
        if (cooldown > 0) cooldown--;
        boolean down = enabled && mc.player != null && mc.currentScreen == null
                && Theme.BINDS[Theme.SPEAR] > 0
                && InputUtil.isKeyPressed(mc.getWindow(), Theme.BINDS[Theme.SPEAR]);
        boolean pressed = down && !wasDown;
        wasDown = down;
        if (!down || originalSlot != -1 || (!pressed && cooldown > 0)) return;

        for (int i = 0; i < 9; i++) {
            if (!mc.player.getInventory().getStack(i).isIn(SPEARS)) continue;
            originalSlot = mc.player.getInventory().getSelectedSlot();
            backTimer = swapBackTicks;
            cooldown = repeatTicks;
            select(mc, i);
            // Same as clicking attack: vanilla handles the jab later this tick
            KeyBinding.onKeyPressed(InputUtil.fromTranslationKey(mc.options.attackKey.getBoundKeyTranslationKey()));
            return;
        }
    }

    public void onEndTick(MinecraftClient mc) {
        if (mc.player == null) {
            originalSlot = -1;
        } else if (originalSlot != -1 && --backTimer <= 0) {
            select(mc, originalSlot);
            originalSlot = -1;
        }
    }

    private void select(MinecraftClient mc, int slot) {
        mc.player.getInventory().setSelectedSlot(slot);
        mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(slot));
    }
}
