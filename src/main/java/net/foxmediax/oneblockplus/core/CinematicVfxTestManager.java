package net.foxmediax.oneblockplus.core;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import dev.vfxweaver.api.VFXAPI;

import net.foxmediax.oneblockplus.core.vfx.Vfx;
import net.foxmediax.oneblockplus.core.vfx.ShapeSpec;
import net.foxmediax.oneblockplus.core.vfx.Easings;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.Map;

public final class CinematicVfxTestManager {

    private static final Identifier SCREEN_FLASH =
            Identifier.fromNamespaceAndPath(
                    "vfxweaver",
                    "screen_flash"
            );

    private static final Identifier CAMERA_SHAKE =
            Identifier.fromNamespaceAndPath(
                    "vfxweaver",
                    "camera_shake"
            );

    private static final Identifier BLUR =
            Identifier.fromNamespaceAndPath(
                    "vfxweaver",
                    "blur"
            );

    private CinematicVfxTestManager() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .then(
                                            Commands.literal("cinematic_vfx_test")
                                                    .requires(
                                                            Commands.hasPermission(
                                                                    Commands.LEVEL_GAMEMASTERS
                                                            )
                                                    )
                                                    .executes(context ->
                                                            runTest(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ cinematic VFX test manager registered."
        );
    }

    /**
     * Запускает комплексную проверку визуальных библиотек.
     */
    private static int runTest(
            CommandSourceStack source
    ) throws CommandSyntaxException {

        ServerPlayer player =
                source.getPlayerOrException();

        ServerLevel level =
                player.level();

        Vec3 center =
                player.position().add(
                        0.0D,
                        1.0D,
                        0.0D
                );

        /*
         * VFX Weaver:
         * экранная вспышка, тряска камеры и размытие.
         */
        playScreenEffect(
                player,
                SCREEN_FLASH
        );

        playScreenEffect(
                player,
                CAMERA_SHAKE
        );

        playScreenEffect(
                player,
                BLUR
        );

        /*
         * AAA Particles:
         * голубо-фиолетовый энергетический взрыв.
         */
        Vfx.emitter()
                .shape(
                        ShapeSpec.sphere(0.35F)
                )
                .count(160)
                .lifetime(50)
                .speed(0.24F)
                .gradient(
                        Easings.EASE_OUT_QUAD,
                        0xF2FFFF,
                        0x70D9FF,
                        0xA04BFF
                )
                .size(
                        0.20F,
                        0.0F,
                        Easings.EASE_OUT_QUAD
                )
                .gravity(
                        0.0F,
                        -0.008F,
                        0.0F
                )
                .spin(2.4F)
                .stretch(1.25F)
                .play(
                        level,
                        center
                );

        /*
         * Энергетический купол AAA.
         */
        Vfx.dome(
                level,
                center,
                2.1F,
                0x7A3DFF,
                34
        );

        /*
         * Визуальный световой импульс AAA.
         */
        Vfx.light(
                level,
                center,
                0x8DEEFF,
                4.5F,
                36
        );

        /*
         * Вертикальный энергетический луч AAA.
         */
        Vfx.beam(
                level,
                center.add(0.0D, -0.5D, 0.0D),
                center.add(0.0D, 3.5D, 0.0D)
        );

        source.sendSuccess(
                () -> Component.literal(
                        "One Block+: AAA cinematic VFX test started."
                ),
                false
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic AAA VFX test started by {}.",
                player.getName().getString()
        );

        return 1;
    }

    /**
     * Запускает встроенный экранный эффект VFX Weaver.
     */
    private static void playScreenEffect(
            ServerPlayer player,
            Identifier effectId
    ) {

        boolean sent =
                VFXAPI.sendEffect(
                        player,
                        effectId,
                        Map.of(),
                        null
                );

        if (!sent) {

            OneBlockPlus.LOGGER.warn(
                    "Could not send VFX Weaver effect: {}",
                    effectId
            );
        }
    }
}