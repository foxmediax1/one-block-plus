package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class CinematicDryNoiseGeneratorMixin {

    @Shadow
    @Final
    @Mutable
    private Holder<NoiseGeneratorSettings> settings;

    @Shadow
    @Final
    @Mutable
    private Supplier<Aquifer.FluidPicker> globalFluidPicker;

    @Unique
    private static final int ONEBLOCKPLUS$DRY_SEA_LEVEL = -65;

    @Unique
    private static final Aquifer.FluidPicker ONEBLOCKPLUS$DRY_FLUID_PICKER =
            (x, y, z) -> new Aquifer.FluidStatus(
                    Integer.MIN_VALUE,
                    Blocks.AIR.defaultBlockState()
            );

    @Inject(
            method = "<init>",
            at = @At("TAIL")
    )
    private void oneblockplus$disableWaterGeneration(
            BiomeSource biomeSource,
            Holder<NoiseGeneratorSettings> originalSettings,
            CallbackInfo ci
    ) {
        if (!oneblockplus$isCinematicDryBiome(biomeSource)) {
            return;
        }

        NoiseGeneratorSettings original = this.settings.value();

        /*
         * Сохраняем исходную форму рельефа,
         * шумы, правила поверхности и генерацию руд.
         *
         * Меняем только параметры, отвечающие за жидкости.
         */
        NoiseGeneratorSettings drySettings =
                new NoiseGeneratorSettings(
                        original.noiseSettings(),
                        original.defaultBlock(),
                        Blocks.AIR.defaultBlockState(),
                        original.noiseRouter(),
                        original.surfaceRule(),
                        original.spawnTarget(),
                        ONEBLOCKPLUS$DRY_SEA_LEVEL,
                        original.disableMobGeneration(),
                        false,
                        original.oreVeinsEnabled(),
                        original.useLegacyRandomSource()
                );

        this.settings = Holder.direct(drySettings);

        /*
         * Принудительно возвращаем воздух
         * для глобального источника жидкости Aquifer.
         */
        this.globalFluidPicker =
                () -> ONEBLOCKPLUS$DRY_FLUID_PICKER;

        OneBlockPlus.LOGGER.info(
                "Cinematic dry world generator initialized. Aquifers disabled; default fluid: air."
        );
    }

    @Unique
    private static boolean oneblockplus$isCinematicDryBiome(
            BiomeSource biomeSource
    ) {
        /*
         * Кинематографическое измерение использует FixedBiomeSource.
         *
         * Не вызываем possibleBiomes(): во время загрузки реестров
         * этот вызов может преждевременно разрешить незагруженные
         * параметры MultiNoiseBiomeSource.
         */
        if (!(biomeSource instanceof FixedBiomeSource fixedBiomeSource)) {
            return false;
        }

        /*
         * Получаем Holder конкретного биома напрямую.
         * unwrapKey() читает ключ ссылки и не требует
         * разрешать значение самого биома.
         */
        Holder<Biome> biomeHolder =
                ((CinematicFixedBiomeSourceAccessor) (Object) fixedBiomeSource)
                        .oneblockplus$getBiome();

        return biomeHolder.unwrapKey()
                .map(key -> key.identifier().equals(
                        OneBlockPlus.id("cinematic_dry_plains")
                ))
                .orElse(false);
    }
}