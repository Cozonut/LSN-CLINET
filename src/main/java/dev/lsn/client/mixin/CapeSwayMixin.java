package dev.lsn.client.mixin;

import dev.lsn.client.module.Cape;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerCapeModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerCapeModel.class)
public class CapeSwayMixin {
    @Shadow @Final private ModelPart cape;

    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V", at = @At("TAIL"))
    private void lsn$wind(PlayerEntityRenderState state, CallbackInfo ci) {
        var player = MinecraftClient.getInstance().player;
        if (!Cape.enabled || player == null || state.id != player.getId()) return;
        double t = System.currentTimeMillis() / 1000.0;
        // Two waves of different speeds so the gusts don't look like a metronome
        // Rotate in the cape's own space, where positive is always away from your back
        float lift = (float) (0.16 + 0.09 * Math.sin(t * 2.3) + 0.04 * Math.sin(t * 5.7));
        cape.rotate(new Quaternionf().rotateX(lift).rotateZ((float) (0.03 * Math.sin(t * 1.7))));
    }
}
