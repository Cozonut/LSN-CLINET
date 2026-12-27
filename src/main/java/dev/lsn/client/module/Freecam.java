package dev.lsn.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

/** Flies the camera while your player stays where it is. */
public final class Freecam {
    public static boolean enabled;
    public static int speed = 12;   // blocks per second
    public static Vec3d pos;
    public static float yaw, pitch;
    private static Object world;
    private static long last;

    private Freecam() {}

    /** Called every frame. Returns false when the normal camera should be used. */
    public static boolean update(Camera camera) {
        var mc = MinecraftClient.getInstance();
        if (!enabled || mc.player == null) {
            pos = null;
            return false;
        }
        long now = System.nanoTime();
        if (pos == null) {
            pos = camera.getCameraPos();
            yaw = camera.getYaw();
            pitch = camera.getPitch();
            world = mc.world;
            last = now;
        }
        if (world != mc.world || !mc.player.isAlive()) {
            enabled = false;
            pos = null;
            return false;
        }
        double seconds = Math.min(0.1, (now - last) / 1e9);
        last = now;
        if (mc.currentScreen == null) {
            var o = mc.options;
            Vec3d forward = Vec3d.fromPolar(0, yaw), right = Vec3d.fromPolar(0, yaw + 90);
            Vec3d move = forward.multiply(axis(o.forwardKey.isPressed(), o.backKey.isPressed()))
                    .add(right.multiply(axis(o.rightKey.isPressed(), o.leftKey.isPressed())))
                    .add(0, axis(o.jumpKey.isPressed(), o.sneakKey.isPressed()), 0);
            double boost = o.sprintKey.isPressed() ? 2 : 1;
            pos = pos.add(move.multiply(speed * boost * seconds));
        }
        return true;
    }

    private static int axis(boolean plus, boolean minus) {
        return (plus ? 1 : 0) - (minus ? 1 : 0);
    }
}
