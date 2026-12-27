package dev.lsn.client.module;

import dev.lsn.client.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;

/** Lines from the crosshair to other players. */
public final class Tracers {
    public static boolean enabled;
    public static int range = 128;

    private Tracers() {}

    public static void render(DrawContext context, float tickProgress) {
        var mc = MinecraftClient.getInstance();
        if (!enabled || mc.world == null || mc.player == null) return;
        var camera = mc.gameRenderer.getCamera();
        Vec3d forward = Vec3d.fromPolar(camera.getPitch(), camera.getYaw());
        Vec3d right = Vec3d.fromPolar(0, camera.getYaw() + 90);
        Vec3d up = right.crossProduct(forward);
        float cx = context.getScaledWindowWidth() / 2f, cy = context.getScaledWindowHeight() / 2f;

        for (var player : mc.world.getPlayers()) {
            if (player == mc.player || !player.isAlive() || mc.player.distanceTo(player) > range) continue;
            Vec3d target = player.getLerpedPos(tickProgress).add(0, player.getHeight() / 2, 0);
            Vec3d offset = target.subtract(camera.getCameraPos());
            double dx, dy;
            if (offset.dotProduct(forward) > 0) {
                Vec3d screen = mc.gameRenderer.project(target);
                dx = screen.x * cx;
                dy = -screen.y * cy;
            } else {
                // Behind you: point off the edge of the screen in its direction
                dx = offset.dotProduct(right);
                dy = -offset.dotProduct(up);
                double scale = 2000 / Math.max(0.001, Math.hypot(dx, dy));
                dx *= scale;
                dy *= scale;
            }
            var matrices = context.getMatrices();
            matrices.pushMatrix();
            matrices.translate(cx, cy);
            matrices.rotate((float) Math.atan2(dy, dx));
            matrices.scale(1, 0.6f);
            context.fill(0, 0, (int) Math.min(2000, Math.hypot(dx, dy)), 1, Theme.get(Theme.TRACER));
            matrices.popMatrix();
        }
    }
}
