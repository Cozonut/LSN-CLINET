package dev.lsn.client.mixin;

import dev.lsn.client.module.PearlEsp;
import dev.lsn.client.module.TurtleEsp;
import dev.lsn.client.module.TrapEsp;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class OutlineMixin {
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void lsn$outlinePearls(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (PearlEsp.enabled && entity.getType() == EntityType.ENDER_PEARL) cir.setReturnValue(true);
        if (TurtleEsp.isMarked(entity) || TrapEsp.isMarked(entity)) cir.setReturnValue(true);
    }
}
