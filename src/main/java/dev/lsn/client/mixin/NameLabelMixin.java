package dev.lsn.client.mixin;

import dev.lsn.client.module.Nametags;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hides the normal nametag while ours is showing. */
@Mixin(LivingEntityRenderer.class)
public class NameLabelMixin {
    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
    private void lsn$hideName(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (Nametags.enabled && entity instanceof PlayerEntity) cir.setReturnValue(false);
    }
}
