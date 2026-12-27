package dev.lsn.client.mixin;

import dev.lsn.client.Theme;
import dev.lsn.client.module.PearlEsp;
import dev.lsn.client.module.TurtleEsp;
import dev.lsn.client.module.TrapEsp;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class OutlineColourMixin {
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void lsn$pearlColour(CallbackInfoReturnable<Integer> cir) {
        if (TrapEsp.isMarked((Entity) (Object) this)) {
            cir.setReturnValue(Theme.get(Theme.TRAP) & 0xFFFFFF);
        }
        if (TurtleEsp.isMarked((Entity) (Object) this)) {
            cir.setReturnValue(Theme.get(Theme.TURTLE) & 0xFFFFFF);
        }
        if (PearlEsp.enabled && ((Entity) (Object) this).getType() == EntityType.ENDER_PEARL) {
            cir.setReturnValue(Theme.get(Theme.PEARL_GLOW) & 0xFFFFFF);
        }
    }
}
