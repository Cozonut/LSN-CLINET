package dev.lsn.client.module;

import dev.lsn.client.mixin.SwirlsAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.TintedParticleEffect;

import java.util.HashSet;
import java.util.Set;

/**
 * Finds nearby players with Turtle Master. The server does not send other players'
 * effects, so this reads their potion particle colours: Resistance plus Slowness.
 */
public final class TurtleEsp {
    public static boolean enabled;
    private static final Set<Integer> found = new HashSet<>();   // entity ids
    private static int timer;

    private TurtleEsp() {}

    public static boolean isMarked(Entity entity) {
        return enabled && found.contains(entity.getId());
    }

    public static void onTick(MinecraftClient mc) {
        if (!enabled || mc.world == null || mc.player == null) {
            found.clear();
            timer = 0;
            return;
        }
        if (timer-- > 0) return;
        timer = 4;   // scan every 5 ticks

        found.clear();
        int resistance = StatusEffects.RESISTANCE.value().getColor() & 0xFFFFFF;
        int slowness = StatusEffects.SLOWNESS.value().getColor() & 0xFFFFFF;
        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player == mc.player || mc.player.squaredDistanceTo(player) > 100) continue;
            if (hasColour(player, resistance) && hasColour(player, slowness)) found.add(player.getId());
        }
    }

    private static boolean hasColour(PlayerEntity player, int colour) {
        for (ParticleEffect effect : player.getDataTracker().get(SwirlsAccessor.lsn$swirls())) {
            if (!(effect instanceof TintedParticleEffect tinted)) continue;
            int rgb = Math.round(tinted.getRed() * 255) << 16
                    | Math.round(tinted.getGreen() * 255) << 8
                    | Math.round(tinted.getBlue() * 255);
            if (rgb == colour) return true;
        }
        return false;
    }
}
