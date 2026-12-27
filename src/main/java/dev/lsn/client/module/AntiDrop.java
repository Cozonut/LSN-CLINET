package dev.lsn.client.module;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;

/** Stops you dropping enchanted golden apples and netherite items. */
public final class AntiDrop {
    public static boolean enabled;

    private AntiDrop() {}

    public static boolean blocks(ItemStack stack) {
        return enabled && !stack.isEmpty() && (stack.isOf(Items.ENCHANTED_GOLDEN_APPLE)
                || Registries.ITEM.getId(stack.getItem()).getPath().contains("netherite"));
    }
}
