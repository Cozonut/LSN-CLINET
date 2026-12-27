package dev.lsn.client.mixin;

import dev.lsn.client.module.AntiDrop;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public class DropMixin {
    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void lsn$keep(boolean entireStack, CallbackInfoReturnable<Boolean> cir) {
        if (AntiDrop.blocks(((ClientPlayerEntity) (Object) this).getMainHandStack())) cir.setReturnValue(false);
    }
}
