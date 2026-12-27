package dev.lsn.client.mixin;

import dev.lsn.client.module.Freecam;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean thirdPerson;
    @Shadow protected abstract void setPos(Vec3d pos);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void lsn$freecam(World area, Entity focused, boolean third, boolean inverse, float tickProgress, CallbackInfo ci) {
        if (!Freecam.update((Camera) (Object) this)) return;
        thirdPerson = true;   // draws your own body
        setRotation(Freecam.yaw, Freecam.pitch);
        setPos(Freecam.pos);
    }
}
