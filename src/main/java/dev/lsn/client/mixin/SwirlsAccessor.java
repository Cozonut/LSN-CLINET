package dev.lsn.client.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(LivingEntity.class)
public interface SwirlsAccessor {
    @Accessor("POTION_SWIRLS")
    static TrackedData<List<ParticleEffect>> lsn$swirls() {
        throw new AssertionError();
    }
}
