package net.foxmediax.oneblockplus.core;

import com.mojang.brigadier.CommandDispatcher;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class MobSpawnEffectManager {

    private MobSpawnEffectManager() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .then(
                                            Commands.literal("mob_spawn_effect")
                                                    .executes(context -> {
                                                        execute(
                                                                context.getSource()
                                                        );
                                                        return 1;
                                                    })
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java mob spawn effects registered."
        );
    }

    private static void execute(CommandSourceStack source) {

        ServerLevel level = source.getLevel();
        Vec3 position = source.getPosition();

        double x = position.x;
        double y = position.y;
        double z = position.z;

        BlockPos soundPosition = BlockPos.containing(
                x,
                y,
                z
        );

        // Звук удара цепи.
        level.playSound(
                null,
                soundPosition,
                SoundEvents.CHAIN_HIT,
                SoundSource.MASTER,
                1.0F,
                0.5F
        );

        // Звук телепортации шалкера.
        level.playSound(
                null,
                soundPosition,
                SoundEvents.SHULKER_TELEPORT,
                SoundSource.MASTER,
                0.6F,
                0.5F
        );

        // Облако частиц над местом появления моба.
        level.sendParticles(
                ParticleTypes.CLOUD,
                true,
                false,
                x,
                y + 2.5,
                z,
                60,
                0.5,
                0.7,
                0.5,
                0.01
        );

        // Удаление блоков на высоте от +2 до +4
        // с выпадением ресурсов.
        clearSpawnSpace(level, x, y, z);
    }

    private static void clearSpawnSpace(
            ServerLevel level,
            double x,
            double y,
            double z
    ) {

        BlockPos basePosition = BlockPos.containing(
                x,
                y,
                z
        );

        for (int offset = 2; offset <= 4; offset++) {

            BlockPos targetPosition =
                    basePosition.above(offset);

            BlockState blockState =
                    level.getBlockState(targetPosition);

            if (blockState.isAir()) {
                continue;
            }

            BlockEntity blockEntity =
                    level.getBlockEntity(targetPosition);

            // Аналог параметра destroy у команды fill.
            Block.dropResources(
                    blockState,
                    level,
                    targetPosition,
                    blockEntity
            );

            level.setBlock(
                    targetPosition,
                    Blocks.AIR.defaultBlockState(),
                    3
            );
        }
    }
}