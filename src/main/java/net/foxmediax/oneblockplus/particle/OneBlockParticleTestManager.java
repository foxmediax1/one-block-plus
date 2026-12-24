package net.foxmediax.oneblockplus.particle;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

/**
 * Временный инструмент проверки собственных частиц.
 */
public final class OneBlockParticleTestManager {

    private OneBlockParticleTestManager() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)
                                    .then(
                                            Commands.literal("particle_test")
                                                    .executes(context ->
                                                            testParticles(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ particle test command registered."
        );
    }

    private static int testParticles(
            net.minecraft.commands.CommandSourceStack source
    ) {

        ServerLevel level =
                source.getLevel();

        Vec3 origin =
                source.getPosition();

        double x = origin.x;
        double y = origin.y + 1.5D;
        double z = origin.z;

        /*
         * Золотая искра.
         */
        spawn(
                level,
                OneBlockParticles.GOLDEN_SPARK,
                x - 2.5D,
                y,
                z
        );

        /*
         * Лесной листок.
         */
        spawn(
                level,
                OneBlockParticles.VERDANT_LEAF,
                x - 1.5D,
                y,
                z
        );

        /*
         * Магический портал.
         */
        spawn(
                level,
                OneBlockParticles.ARCANE_PORTAL,
                x - 0.5D,
                y,
                z
        );

        /*
         * Метеоритный жар.
         */
        spawn(
                level,
                OneBlockParticles.METEOR_EMBER,
                x + 0.5D,
                y,
                z
        );

        /*
         * Лесной туман.
         */
        spawn(
                level,
                OneBlockParticles.FOREST_MIST,
                x + 1.5D,
                y,
                z
        );

        /*
         * Кристальный осколок.
         */
        spawn(
                level,
                OneBlockParticles.CRYSTAL_SHARD,
                x + 2.5D,
                y,
                z
        );

        source.sendSuccess(
                () -> Component.literal(
                        "One Block+: тест шести собственных частиц запущен."
                ),
                false
        );

        return 1;
    }

    private static void spawn(
            ServerLevel level,
            net.minecraft.core.particles.SimpleParticleType particle,
            double x,
            double y,
            double z
    ) {

        level.sendParticles(
                particle,
                true,
                false,
                x,
                y,
                z,
                12,
                0.18D,
                0.18D,
                0.18D,
                0.025D
        );
    }
}