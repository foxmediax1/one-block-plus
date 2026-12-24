package net.foxmediax.oneblockplus.client;

import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;

import net.minecraft.client.particle.EndRodParticle;
import net.minecraft.client.particle.FlameParticle;
import net.minecraft.client.particle.LargeSmokeParticle;
import net.minecraft.client.particle.PortalParticle;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.particle.OneBlockParticles;

/**
 * Клиентская регистрация внешнего вида и поведения
 * собственных частиц One Block+.
 */
public final class OneBlockParticlesClient {

    private OneBlockParticlesClient() {
    }

    public static void register() {

        ParticleProviderRegistry registry =
                ParticleProviderRegistry.getInstance();

        /*
         * Золотая искра.
         */
        registry.register(
                OneBlockParticles.GOLDEN_SPARK,
                EndRodParticle.Provider::new
        );

        /*
         * Лесной листок.
         */
        registry.register(
                OneBlockParticles.VERDANT_LEAF,
                EndRodParticle.Provider::new
        );

        /*
         * Магический портал.
         */
        registry.register(
                OneBlockParticles.ARCANE_PORTAL,
                PortalParticle.Provider::new
        );

        /*
         * Метеоритный жар.
         */
        registry.register(
                OneBlockParticles.METEOR_EMBER,
                FlameParticle.Provider::new
        );

        /*
         * Лесной туман.
         */
        registry.register(
                OneBlockParticles.FOREST_MIST,
                LargeSmokeParticle.Provider::new
        );

        /*
         * Кристальный осколок.
         */
        registry.register(
                OneBlockParticles.CRYSTAL_SHARD,
                EndRodParticle.Provider::new
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ custom particle providers registered."
        );
    }
}