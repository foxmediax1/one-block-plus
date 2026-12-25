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

                    functionId("build_landscape"),

                    functionId("build_cliffs"),

                    functionId("build_village"),

                    functionId("build_gardens"),

                    functionId("build_meadow"),

                    functionId("build_life"),

                    functionId("build_details")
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
     * Запускает предпросмотр фиксированной деревни.
     *
     * Важно:
     * Строительство никогда не запускается в текущем измерении
     * напрямую. Вместо этого используется единая система перехода
     * в one-block-plus:cinematic_world.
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
         * Проверяем всю цепочку строительства до перехода
         * в отдельное измерение.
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
         * Используем общий механизм перехода.
         *
         * Он:
         * 1. Сохраняет исходный мир и позицию игрока.
         * 2. Получает one-block-plus:cinematic_world.
         * 3. Выполняет world_prepare именно там.
         * 4. Перемещает игрока в отдельное измерение.
         */
        return CinematicDimensionManager.previewWorld(source);
    }
}