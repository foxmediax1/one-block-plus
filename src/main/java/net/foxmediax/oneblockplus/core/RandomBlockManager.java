package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class RandomBlockManager {

    private static final String RANDOM_BLOCK_OBJECTIVE =
            "ija-a4-random-block-type";

    private static boolean missingObjectiveLogged;

    private RandomBlockManager() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .then(
                                            Commands.literal("random_block_01")
                                                    .executes(context ->
                                                            generatePhaseOneBlock(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java random block manager registered."
        );
    }

    private static int generatePhaseOneBlock(
            CommandSourceStack source
    ) {

        Entity marker = source.getEntity();

        if (marker == null
                || marker.getType() != EntityType.MARKER) {

            OneBlockPlus.LOGGER.warn(
                    "Random block generation requires a marker executor."
            );

            return 0;
        }

        ServerLevel level = source.getLevel();

        // Исходный диапазон: random value 1..181.
        int randomValue = level.getRandom().nextInt(181) + 1;

        // Сохраняем результат в исходный scoreboard objective.
        Objective objective =
                level.getScoreboard()
                        .getObjective(RANDOM_BLOCK_OBJECTIVE);

        if (objective != null) {

            ScoreAccess randomScore =
                    level.getScoreboard()
                            .getOrCreatePlayerScore(
                                    marker,
                                    objective
                            );

            randomScore.set(randomValue);

            missingObjectiveLogged = false;

        } else if (!missingObjectiveLogged) {

            OneBlockPlus.LOGGER.error(
                    "Random block scoreboard objective is missing."
            );

            missingObjectiveLogged = true;
        }

        // Выбор блока с точным сохранением исходных диапазонов.
        BlockState selectedBlock;

        if (randomValue <= 90) {
            selectedBlock = Blocks.GRASS_BLOCK.defaultBlockState();

        } else if (randomValue <= 115) {
            selectedBlock = Blocks.CLAY.defaultBlockState();

        } else if (randomValue <= 130) {
            selectedBlock = Blocks.PODZOL.defaultBlockState();

        } else if (randomValue <= 150) {
            selectedBlock = Blocks.OAK_LOG.defaultBlockState();

        } else if (randomValue <= 165) {
            selectedBlock = Blocks.BIRCH_LOG.defaultBlockState();

        } else if (randomValue <= 175) {
            selectedBlock = Blocks.MELON.defaultBlockState();

        } else {
            selectedBlock = Blocks.PUMPKIN.defaultBlockState();
        }

        BlockPos position = marker.blockPosition();

        // Аналог исходной команды setblock ~ ~ ~.
        level.setBlock(
                position,
                selectedBlock,
                3
        );

        return 1;
    }
}