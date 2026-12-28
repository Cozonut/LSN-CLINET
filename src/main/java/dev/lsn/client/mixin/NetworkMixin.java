package dev.lsn.client.mixin;

import dev.lsn.client.module.ChainCounter;
import dev.lsn.client.module.Nametags;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class NetworkMixin {
    @Inject(method = "onEntityStatus", at = @At("TAIL"))
    private void lsn$totemPops(EntityStatusS2CPacket packet, CallbackInfo ci) {
        var world = MinecraftClient.getInstance().world;
        if (world == null) return;
        var entity = packet.getEntity(world);
        if (entity != null && (packet.getStatus() == 35 || packet.getStatus() == 3)) {
            dev.lsn.client.module.Honorable.popOrDeath(entity.getId());
        }
        if (!(entity instanceof PlayerEntity player)) return;
        if (packet.getStatus() == 35) Nametags.pops.merge(player.getUuid(), 1, Integer::sum);   // totem used
        if (packet.getStatus() == 3) Nametags.pops.remove(player.getUuid());                    // death
    }

    @Inject(method = "onEntityDamage", at = @At("TAIL"))
    private void lsn$resetChain(EntityDamageS2CPacket packet, CallbackInfo ci) {
        var player = MinecraftClient.getInstance().player;
        if (player != null && packet.entityId() == player.getId()) {
            ChainCounter.count = 0;
            dev.lsn.client.module.Freecam.enabled = false;   // come back if you're attacked
        }
    }
}
