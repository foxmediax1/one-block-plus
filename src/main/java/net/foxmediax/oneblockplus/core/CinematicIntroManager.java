package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.List;

public final class CinematicIntroManager {

    private static final List<Identifier> REQUIRED_FUNCTIONS =
            List.of(

                    functionId("world_prepare"),

                    functionId("reset_fixed_layout"),

                    functionId("build_landscape_in_dimension"),

                    functionId("build_landscape"),

                    functionId("build_village")
            );

    private CinematicIntroManager() {
    }

    private static Identifier functionId(
            String path
    ) {

        return Identifier.fromNamespaceAndPath(
                OneBlockPlus.MOD_ID,
                "cinematic/intro/" + path
        );
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .then(
                                            Commands.literal("cinematic_scene_preview")
                                                    .requires(
                                                            Commands.hasPermission(
                                                                    Commands.LEVEL_GAMEMASTERS
                                                            )
                                                    )
                                                    .executes(context ->
                                                            previewScene(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ cinematic intro manager registered."
        );
    }

    /**
     * Запускает предпросмотр деревни
     * через отдельное измерение кат-сцены.
     */
    private static int previewScene(
            CommandSourceStack source
    ) throws com.mojang.brigadier.exceptions.CommandSyntaxException {

        if (!(source.getEntity() instanceof ServerPlayer)) {

            source.sendFailure(
                    Component.literal(
                            "This command can only be used by a player."
                    )
            );

            return 0;
        }

        MinecraftServer server =
                source.getServer();

        if (!server.isSingleplayer()) {

            source.sendFailure(
                    Component.literal(
                            "Cinematic scene preview is currently available only in singleplayer."
                    )
            );

            return 0;
        }

        /*
         * Проверяем наличие всех необходимых функций.
         */
        for (Identifier functionId : REQUIRED_FUNCTIONS) {

            if (server.getFunctions()
                    .get(functionId)
                    .isEmpty()) {

                OneBlockPlus.LOGGER.error(
                        "Required cinematic function is not loaded: {}",
                        functionId
                );

                source.sendFailure(
                        Component.literal(
                                "One Block+: function is missing or failed to load: "
                                        + functionId
                        )
                );

                return 0;
            }
        }

        /*
         * Передаём управление менеджеру измерения.
         * Он выполняет world_prepare именно в cinematic_world.
         */
        return CinematicDimensionManager.previewWorld(source);
    }
}