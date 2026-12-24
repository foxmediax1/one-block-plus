package net.foxmediax.oneblockplus.particle;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;

import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

import net.foxmediax.oneblockplus.OneBlockPlus;

/**
 * Общие типы собственных частиц One Block+.
 */
public final class OneBlockParticles {

    public static final SimpleParticleType GOLDEN_SPARK =
            FabricParticleTypes.simple();

    public static final SimpleParticleType VERDANT_LEAF =
            FabricParticleTypes.simple();

    public static final SimpleParticleType ARCANE_PORTAL =
            FabricParticleTypes.simple();

    public static final SimpleParticleType METEOR_EMBER =
            FabricParticleTypes.simple();

    public static final SimpleParticleType FOREST_MIST =
            FabricParticleTypes.simple();

    public static final SimpleParticleType CRYSTAL_SHARD =
            FabricParticleTypes.simple();

    private OneBlockParticles() {
    }

    /**
     * Регистрирует все частицы в реестре Minecraft.
     */
    public static void register() {

        register("golden_spark", GOLDEN_SPARK);
        register("verdant_leaf", VERDANT_LEAF);
        register("arcane_portal", ARCANE_PORTAL);
        register("meteor_ember", METEOR_EMBER);
        register("forest_mist", FOREST_MIST);
        register("crystal_shard", CRYSTAL_SHARD);

        OneBlockPlus.LOGGER.info(
                "One Block+ custom particle types registered."
        );
    }

    private static void register(
            String path,
            SimpleParticleType particle
    ) {

        Registry.register(
                BuiltInRegistries.PARTICLE_TYPE,
                OneBlockPlus.id(path),
                particle
        );
    }
}