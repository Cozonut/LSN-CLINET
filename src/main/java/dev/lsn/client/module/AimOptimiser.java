package dev.lsn.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/** Lowers mouse speed while you are in water and aiming at a player. */
public final class AimOptimiser {
    public static boolean enabled;
    public static int slow = 40;   // percent slower
    public static int range = 6;   // blocks

    private AimOptimiser() {}

    public static double factor(Entity looker) {
        var mc = MinecraftClient.getInstance();
        if (!enabled || looker != mc.player || mc.world == null || !mc.player.isTouchingWater()) return 1;
        Vec3d eye = mc.player.getEyePos();
        Vec3d end = eye.add(mc.player.getRotationVec(1).multiply(range));
        for (var other : mc.world.getPlayers()) {
            if (other != mc.player && other.isAlive() && !Friends.is(other) && mc.player.canSee(other)
                    && other.getBoundingBox().expand(0.1).raycast(eye, end).isPresent()) {
                return 1 - slow / 100.0;
            }
        }
        return 1;
    }
}
