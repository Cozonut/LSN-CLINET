package dev.lsn.client.mixin;

import dev.lsn.client.module.AimOptimiser;
import dev.lsn.client.module.Freecam;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class LookMixin {
    @ModifyVariable(method = "changeLookDirection", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private double lsn$slowX(double delta) {
        return delta * AimOptimiser.factor((Entity) (Object) this);
    }

    @ModifyVariable(method = "changeLookDirection", at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private double lsn$slowY(double delta) {
        return delta * AimOptimiser.factor((Entity) (Object) this);
    }

    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void lsn$freecamLook(double dx, double dy, CallbackInfo ci) {
        if (!Freecam.enabled || Freecam.pos == null || (Object) this != MinecraftClient.getInstance().player) return;
        Freecam.yaw += (float) dx * 0.15f;
        Freecam.pitch = Math.max(-90, Math.min(90, Freecam.pitch + (float) dy * 0.15f));
        ci.cancel();
    }
}
