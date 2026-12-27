package dev.lsn.client.mixin;

import dev.lsn.client.module.Cosmetics;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses your own model while an emote plays. */
@Mixin(PlayerEntityModel.class)
public class EmoteMixin {
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V", at = @At("TAIL"))
    private void lsn$emote(PlayerEntityRenderState state, CallbackInfo ci) {
        var player = MinecraftClient.getInstance().player;
        float t = Cosmetics.emoteTime();
        if (t < 0 || player == null || state.id != player.getId()) return;
        BipedEntityModel<?> model = (BipedEntityModel<?>) (Object) this;
        var right = model.rightArm;
        var left = model.leftArm;
        float swing = (float) Math.sin(t * 10);
        switch (Cosmetics.emote) {
            case 0 -> { right.pitch = 0; right.roll = 2.6f + 0.4f * swing; }               // wave
            case 1 -> {                                                                   // dab
                right.pitch = -1.6f; right.yaw = -0.9f;
                left.pitch = -1.9f; left.yaw = -0.9f; left.roll = -0.6f;
                model.head.pitch = 0.5f; model.head.yaw = -0.4f;
            }
            case 2 -> { right.pitch = 0; left.pitch = 0; right.roll = 1.57f; left.roll = -1.57f; }   // T-pose
            case 3 -> {                                                                   // clap
                right.pitch = -1.4f; left.pitch = -1.4f;
                right.yaw = -0.35f - 0.25f * swing; left.yaw = 0.35f + 0.25f * swing;
            }
            default -> {                                                                  // dance
                right.pitch = -2.4f + swing; left.pitch = -2.4f - swing;
                model.head.roll = 0.2f * swing;
            }
        }
    }
}
