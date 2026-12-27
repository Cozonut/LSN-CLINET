package dev.lsn.client.mixin;

import dev.lsn.client.module.Freecam;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps your player still while Freecam is on. */
@Mixin(KeyboardInput.class)
public class InputMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void lsn$stayStill(CallbackInfo ci) {
        if (!Freecam.enabled) return;
        playerInput = PlayerInput.DEFAULT;
        movementVector = Vec2f.ZERO;
    }
}
