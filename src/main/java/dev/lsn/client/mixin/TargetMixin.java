package dev.lsn.client.mixin;

import dev.lsn.client.module.Freecam;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In Freecam, the crosshair targets what the camera sees, if your player can reach it. */
@Mixin(GameRenderer.class)
public class TargetMixin {
    @Inject(method = "updateCrosshairTarget", at = @At("TAIL"))
    private void lsn$freecamTarget(float tickProgress, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Freecam.enabled || Freecam.pos == null || mc.player == null || mc.world == null) return;
        Vec3d start = Freecam.pos;
        Vec3d look = Vec3d.fromPolar(Freecam.pitch, Freecam.yaw);
        Vec3d end = start.add(look.multiply(64));
        HitResult hit = mc.world.raycast(new RaycastContext(start, end,
                RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, mc.player));
        double limit = hit.getType() == HitResult.Type.MISS ? 64 * 64 : hit.getPos().squaredDistanceTo(start);
        EntityHitResult entity = ProjectileUtil.raycast(mc.player, start, end, new Box(start, end).expand(1),
                e -> e != mc.player && !e.isSpectator() && e.canHit(), limit);
        if (entity != null) hit = entity;

        mc.targetedEntity = null;
        boolean reachable = entity != null
                ? mc.player.canInteractWithEntity(entity.getEntity(), 0)
                : hit instanceof BlockHitResult block && mc.player.canInteractWithBlockAt(block.getBlockPos(), 0);
        if (hit.getType() != HitResult.Type.MISS && reachable) {
            mc.crosshairTarget = hit;
            if (entity != null) mc.targetedEntity = entity.getEntity();
        } else {
            mc.crosshairTarget = BlockHitResult.createMissed(end, Direction.UP, BlockPos.ofFloored(end));
        }
    }
}
