package dev.lsn.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** After you hit a player, keeps your crosshair on them. */
public final class AimOptimiser {
    public static boolean enabled;
    public static int slow = 40;   // percent slower at the edge of the hitbox
    public static int range = 6;
    public static int pull = 8;    // how quickly the crosshair is brought back
    public static int waterOnly = 1;
    private static PlayerEntity target;
    private static long lastHit, lastFrame;

    private AimOptimiser() {}

    public static void hit(Entity entity) {
        if (enabled && entity instanceof PlayerEntity player && !Friends.is(player)) {
            target = player;
            lastHit = System.currentTimeMillis();
        }
    }

    // The target is dropped after 8 seconds without a hit
    private static boolean active(MinecraftClient mc) {
        if (!enabled || mc.player == null || target == null || mc.currentScreen != null || Freecam.enabled) return false;
        if (!target.isAlive() || target.getEntityWorld() != mc.world || System.currentTimeMillis() - lastHit > 8000) {
            target = null;
            return false;
        }
        return mc.player.distanceTo(target) <= range && mc.player.canSee(target)
                && (waterOnly == 0 || mc.player.isTouchingWater());
    }

    // 0 at the middle of the hitbox, 1 at about its edge
    private static double offCentre(MinecraftClient mc) {
        Vec3d to = target.getBoundingBox().getCenter().subtract(mc.player.getEyePos());
        double cos = to.normalize().dotProduct(mc.player.getRotationVec(1));
        double angle = Math.acos(Math.max(-1, Math.min(1, cos)));
        return angle / Math.atan2(0.5, to.length());
    }

    public static double factor(Entity looker) {
        var mc = MinecraftClient.getInstance();
        if (looker != mc.player || !active(mc)) return 1;
        return 1 - slow / 100.0 * Math.min(1, offCentre(mc));
    }

    /** Every frame: if the crosshair has left the hitbox, ease it back. */
    public static void frame() {
        var mc = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float seconds = Math.min(0.05f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        if (!active(mc)) return;
        Vec3d eye = mc.player.getEyePos();
        Vec3d end = eye.add(mc.player.getRotationVec(1).multiply(range + 1));
        if (target.getBoundingBox().expand(-0.05).raycast(eye, end).isPresent()) return;

        Vec3d to = target.getBoundingBox().getCenter().subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90;
        float pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
        float step = Math.min(1, pull * seconds);
        mc.player.setYaw(mc.player.getYaw() + MathHelper.wrapDegrees(yaw - mc.player.getYaw()) * step);
        mc.player.setPitch(mc.player.getPitch() + (pitch - mc.player.getPitch()) * step);
    }
}
