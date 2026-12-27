package dev.lsn.client.mixin;

import dev.lsn.client.module.AntiDrop;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class ClickDropMixin {
    @Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
    private void lsn$keep(int syncId, int slotId, int button, SlotActionType action, PlayerEntity player, CallbackInfo ci) {
        var handler = player.currentScreenHandler;
        boolean throwing = action == SlotActionType.THROW && slotId >= 0 && slotId < handler.slots.size()
                && AntiDrop.blocks(handler.getSlot(slotId).getStack());
        // -999 means clicking outside the inventory window
        if (throwing || slotId == -999 && AntiDrop.blocks(handler.getCursorStack())) ci.cancel();
    }
}
