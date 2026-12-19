
package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class SpawnChunkManager {

    private SpawnChunkManager() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)
                                    .then(
                                            Commands.literal("force_spawn_chunks")
                                                    .executes(context -> {

                                                        ServerLevel level =
                                                                context.getSource().getLevel();

                                                        forceSpawnChunks(level);

                                                        return 1;
                                                    })
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java spawn chunk manager registered."
        );
    }

    /**
     * Аналог infinite-block/forceload-spawn-chunks.mcfunction.
     *
     * Загружает четыре чанка вокруг координат начала мира.
     */
    private static void forceSpawnChunks(ServerLevel level) {

        level.setChunkForced(0, 0, true);
        level.setChunkForced(0, -1, true);
        level.setChunkForced(-1, 0, true);
        level.setChunkForced(-1, -1, true);
    }
}
