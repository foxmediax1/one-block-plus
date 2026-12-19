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
                                    .then(
                                            Commands.literal("random_block_02")
                                                    .executes(context ->
                                                            generatePhaseTwoBlock(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                                    .then(
                                            Commands.literal("random_block_03")
                                                    .executes(context ->
                                                            generatePhaseThreeBlock(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                                    .then(
                                            Commands.literal("random_block_04")
                                                    .executes(context ->
                                                            generatePhaseFourBlock(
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

        Entity marker = getMarker(source);

        if (marker == null) {
            return 0;
        }

        ServerLevel level = source.getLevel();

        int randomValue = generateRandomValue(
                level,
                marker,
                181
        );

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

        placeBlock(level, marker, selectedBlock);

        return 1;
    }

    private static int generatePhaseTwoBlock(
            CommandSourceStack source
    ) {

        Entity marker = getMarker(source);

        if (marker == null) {
            return 0;
        }

        ServerLevel level = source.getLevel();

        int randomValue = generateRandomValue(
                level,
                marker,
                510
        );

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
        } else if (randomValue <= 181) {
            selectedBlock = Blocks.PUMPKIN.defaultBlockState();
        } else if (randomValue <= 281) {
            selectedBlock = Blocks.STONE.defaultBlockState();
        } else if (randomValue <= 326) {
            selectedBlock = Blocks.GRAVEL.defaultBlockState();
        } else if (randomValue <= 366) {
            selectedBlock = Blocks.DIRT.defaultBlockState();
        } else if (randomValue <= 396) {
            selectedBlock = Blocks.DARK_OAK_LOG.defaultBlockState();
        } else if (randomValue <= 416) {
            selectedBlock = Blocks.GRANITE.defaultBlockState();
        } else if (randomValue <= 436) {
            selectedBlock = Blocks.DIORITE.defaultBlockState();
        } else if (randomValue <= 456) {
            selectedBlock = Blocks.ANDESITE.defaultBlockState();
        } else if (randomValue <= 476) {
            selectedBlock = Blocks.CALCITE.defaultBlockState();
        } else if (randomValue <= 496) {
            selectedBlock = Blocks.COAL_ORE.defaultBlockState();
        } else {
            selectedBlock = Blocks.IRON_ORE.defaultBlockState();
        }

        placeBlock(level, marker, selectedBlock);

        return 1;
    }

    private static int generatePhaseThreeBlock(
            CommandSourceStack source
    ) {

        Entity marker = getMarker(source);

        if (marker == null) {
            return 0;
        }

        ServerLevel level = source.getLevel();

        int randomValue = generateRandomValue(
                level,
                marker,
                923
        );

        BlockState selectedBlock;

        if (randomValue <= 170) {
            selectedBlock = Blocks.GRASS_BLOCK.defaultBlockState();
        } else if (randomValue <= 195) {
            selectedBlock = Blocks.CLAY.defaultBlockState();
        } else if (randomValue <= 210) {
            selectedBlock = Blocks.PODZOL.defaultBlockState();
        } else if (randomValue <= 230) {
            selectedBlock = Blocks.OAK_LOG.defaultBlockState();
        } else if (randomValue <= 245) {
            selectedBlock = Blocks.BIRCH_LOG.defaultBlockState();
        } else if (randomValue <= 255) {
            selectedBlock = Blocks.MELON.defaultBlockState();
        } else if (randomValue <= 261) {
            selectedBlock = Blocks.PUMPKIN.defaultBlockState();
        } else if (randomValue <= 436) {
            selectedBlock = Blocks.STONE.defaultBlockState();
        } else if (randomValue <= 501) {
            selectedBlock = Blocks.GRAVEL.defaultBlockState();
        } else if (randomValue <= 541) {
            selectedBlock = Blocks.DIRT.defaultBlockState();
        } else if (randomValue <= 571) {
            selectedBlock = Blocks.DARK_OAK_LOG.defaultBlockState();
        } else if (randomValue <= 611) {
            selectedBlock = Blocks.GRANITE.defaultBlockState();
        } else if (randomValue <= 651) {
            selectedBlock = Blocks.DIORITE.defaultBlockState();
        } else if (randomValue <= 691) {
            selectedBlock = Blocks.ANDESITE.defaultBlockState();
        } else if (randomValue <= 731) {
            selectedBlock = Blocks.CALCITE.defaultBlockState();
        } else if (randomValue <= 769) {
            selectedBlock = Blocks.COAL_ORE.defaultBlockState();
        } else if (randomValue <= 798) {
            selectedBlock = Blocks.IRON_ORE.defaultBlockState();
        } else if (randomValue <= 838) {
            selectedBlock = Blocks.SNOW_BLOCK.defaultBlockState();
        } else if (randomValue <= 888) {
            selectedBlock = Blocks.SPRUCE_LOG.defaultBlockState();
        } else if (randomValue <= 913) {
            selectedBlock = Blocks.PACKED_ICE.defaultBlockState();
        } else if (randomValue <= 918) {
            selectedBlock = Blocks.GOLD_ORE.defaultBlockState();
        } else {
            selectedBlock = Blocks.AMETHYST_BLOCK.defaultBlockState();
        }

        placeBlock(level, marker, selectedBlock);

        return 1;
    }

    private static int generatePhaseFourBlock(
            CommandSourceStack source
    ) {

        Entity marker = getMarker(source);

        if (marker == null) {
            return 0;
        }

        ServerLevel level = source.getLevel();

        int randomValue = generateRandomValue(
                level,
                marker,
                1391
        );

        BlockState selectedBlock;

        if (randomValue <= 170) {
            selectedBlock = Blocks.GRASS_BLOCK.defaultBlockState();
        } else if (randomValue <= 215) {
            selectedBlock = Blocks.CLAY.defaultBlockState();
        } else if (randomValue <= 230) {
            selectedBlock = Blocks.PODZOL.defaultBlockState();
        } else if (randomValue <= 250) {
            selectedBlock = Blocks.OAK_LOG.defaultBlockState();
        } else if (randomValue <= 265) {
            selectedBlock = Blocks.BIRCH_LOG.defaultBlockState();
        } else if (randomValue <= 275) {
            selectedBlock = Blocks.MELON.defaultBlockState();
        } else if (randomValue <= 281) {
            selectedBlock = Blocks.PUMPKIN.defaultBlockState();
        } else if (randomValue <= 470) {
            selectedBlock = Blocks.STONE.defaultBlockState();
        } else if (randomValue <= 535) {
            selectedBlock = Blocks.GRAVEL.defaultBlockState();
        } else if (randomValue <= 575) {
            selectedBlock = Blocks.DIRT.defaultBlockState();
        } else if (randomValue <= 605) {
            selectedBlock = Blocks.DARK_OAK_LOG.defaultBlockState();
        } else if (randomValue <= 645) {
            selectedBlock = Blocks.GRANITE.defaultBlockState();
        } else if (randomValue <= 685) {
            selectedBlock = Blocks.DIORITE.defaultBlockState();
        } else if (randomValue <= 725) {
            selectedBlock = Blocks.ANDESITE.defaultBlockState();
        } else if (randomValue <= 765) {
            selectedBlock = Blocks.CALCITE.defaultBlockState();
        } else if (randomValue <= 815) {
            selectedBlock = Blocks.COAL_ORE.defaultBlockState();
        } else if (randomValue <= 862) {
            selectedBlock = Blocks.IRON_ORE.defaultBlockState();
        } else if (randomValue <= 902) {
            selectedBlock = Blocks.SNOW_BLOCK.defaultBlockState();
        } else if (randomValue <= 952) {
            selectedBlock = Blocks.SPRUCE_LOG.defaultBlockState();
        } else if (randomValue <= 977) {
            selectedBlock = Blocks.PACKED_ICE.defaultBlockState();
        } else if (randomValue <= 994) {
            selectedBlock = Blocks.GOLD_ORE.defaultBlockState();
        } else if (randomValue <= 999) {
            selectedBlock = Blocks.AMETHYST_BLOCK.defaultBlockState();
        } else if (randomValue <= 1079) {
            selectedBlock = Blocks.PRISMARINE.defaultBlockState();
        } else if (randomValue <= 1149) {
            selectedBlock = Blocks.SAND.defaultBlockState();
        } else if (randomValue <= 1189) {
            selectedBlock = Blocks.PRISMARINE_BRICKS.defaultBlockState();
        } else if (randomValue <= 1219) {
            selectedBlock = Blocks.DARK_PRISMARINE.defaultBlockState();
        } else if (randomValue <= 1239) {
            selectedBlock = Blocks.MUD.defaultBlockState();
        } else if (randomValue <= 1259) {
            selectedBlock = Blocks.SEA_LANTERN.defaultBlockState();
        } else if (randomValue <= 1284) {
            selectedBlock = Blocks.DRIPSTONE_BLOCK.defaultBlockState();
        } else if (randomValue <= 1299) {
            selectedBlock = Blocks.HORN_CORAL_BLOCK.defaultBlockState();
        } else if (randomValue <= 1314) {
            selectedBlock = Blocks.BRAIN_CORAL_BLOCK.defaultBlockState();
        } else if (randomValue <= 1344) {
            selectedBlock = Blocks.MANGROVE_LOG.defaultBlockState();
        } else if (randomValue <= 1357) {
            selectedBlock = Blocks.SPONGE.defaultBlockState();
        } else if (randomValue <= 1369) {
            selectedBlock = Blocks.FIRE_CORAL_BLOCK.defaultBlockState();
        } else if (randomValue <= 1379) {
            selectedBlock = Blocks.BUBBLE_CORAL_BLOCK.defaultBlockState();
        } else if (randomValue <= 1389) {
            selectedBlock = Blocks.TUBE_CORAL_BLOCK.defaultBlockState();
        } else {
            selectedBlock = Blocks.DIAMOND_ORE.defaultBlockState();
        }

        placeBlock(level, marker, selectedBlock);

        return 1;
    }

    private static Entity getMarker(
            CommandSourceStack source
    ) {

        Entity marker = source.getEntity();

        if (marker == null
                || marker.getType() != EntityType.MARKER) {

            OneBlockPlus.LOGGER.warn(
                    "Random block generation requires a marker executor."
            );

            return null;
        }

        return marker;
    }

    private static int generateRandomValue(
            ServerLevel level,
            Entity marker,
            int maximum
    ) {

        int randomValue =
                level.getRandom().nextInt(maximum) + 1;

        Objective objective =
                level.getScoreboard().getObjective(
                        RANDOM_BLOCK_OBJECTIVE
                );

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

        return randomValue;
    }

    private static void placeBlock(
            ServerLevel level,
            Entity marker,
            BlockState block
    ) {

        BlockPos position = marker.blockPosition();

        level.setBlock(
                position,
                block,
                3
        );
    }
}