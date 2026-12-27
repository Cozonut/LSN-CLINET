package dev.lsn.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

import java.util.concurrent.ThreadLocalRandom;

/** Hold left click for half a second to start auto clicking. */
public final class CannonBreaker {
    public static boolean enabled;
    public static int minCps = 16, maxCps = 23;
    private static long heldSince;
    private static double owed;

    private CannonBreaker() {}

    public static void onTick(MinecraftClient mc) {
        if (!enabled || mc.player == null || mc.currentScreen != null || !mc.options.attackKey.isPressed()) {
            heldSince = 0;
            owed = 0;
            return;
        }
        long now = System.currentTimeMillis();
        if (heldSince == 0) heldSince = now;
        if (now - heldSince < 500) return;

        int low = Math.min(minCps, maxCps), high = Math.max(minCps, maxCps);
        owed += ThreadLocalRandom.current().nextInt(low, high + 1) / 20.0;   // 20 ticks a second
        var key = InputUtil.fromTranslationKey(mc.options.attackKey.getBoundKeyTranslationKey());
        for (; owed >= 1; owed--) KeyBinding.onKeyPressed(key);
    }
}
