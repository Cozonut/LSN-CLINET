package dev.lsn.client.mixin;

import dev.lsn.client.module.Friends;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cancels the whole attack if a friend is in the way, which also covers spear jabs. */
@Mixin(MinecraftClient.class)
public class FriendMixin {
    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void lsn$spareFriends(CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient mc = (MinecraftClient) (Object) this;
        if (!Friends.noDamage || mc.player == null || mc.world == null) return;
        if (Friends.is(mc.targetedEntity)) {
            cir.setReturnValue(false);
            return;
        }
        Vec3d eye = mc.player.getEyePos();
        Vec3d end = eye.add(mc.player.getRotationVec(1).multiply(5));
        for (var other : mc.world.getPlayers()) {
            if (other != mc.player && Friends.is(other)
                    && (other.getBoundingBox().expand(0.2).raycast(eye, end).isPresent()
                    || other.getBoundingBox().contains(eye))) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
