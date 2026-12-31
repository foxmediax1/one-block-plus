package net.foxmediax.oneblockplus.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FixedBiomeSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FixedBiomeSource.class)
public interface CinematicFixedBiomeSourceAccessor {

    @Accessor("biome")
    Holder<Biome> oneblockplus$getBiome();
}