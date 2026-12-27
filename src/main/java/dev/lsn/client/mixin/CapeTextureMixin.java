package dev.lsn.client.mixin;

import dev.lsn.client.module.Cape;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListEntry.class)
public class CapeTextureMixin {
    @Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true)
    private void lsn$cape(CallbackInfoReturnable<SkinTextures> cir) {
        var mc = MinecraftClient.getInstance();
        if (!Cape.enabled || mc.player == null || mc.getNetworkHandler() == null
                || mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid()) != (Object) this) return;
        SkinTextures skin = cir.getReturnValue();
        var cape = new AssetInfo.TextureAssetInfo(Identifier.of("lsnclient", "lsn/cape" + dev.lsn.client.module.Cosmetics.cape));
        cir.setReturnValue(new SkinTextures(skin.body(), cape, skin.elytra(), skin.model(), skin.secure()));
    }
}
